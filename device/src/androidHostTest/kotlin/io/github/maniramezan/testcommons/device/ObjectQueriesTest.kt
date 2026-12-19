package io.github.maniramezan.testcommons.device

import androidx.test.uiautomator.StaleObjectException
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ObjectQueriesTest {
    @Test
    fun checksBeforeScrollingEvenWithNoBudget() {
        for (budget in listOf(-1, 0, 1)) {
            assertEquals("visible", scrollWithinBudget(budget, { "visible" }, { error("unexpected scroll") }))
        }
        assertNull(scrollWithinBudget(0, { null }, { error("unexpected scroll") }))
        assertNull(scrollWithinBudget(-1, { null }, { error("unexpected scroll") }))
    }

    @Test
    fun checksAfterTheLastScroll() {
        var scrolls = 0
        val target = scrollWithinBudget(3, { "target".takeIf { scrolls == 3 } }) {
            scrolls++
            true
        }
        assertEquals("target", target)
        assertEquals(3, scrolls)
    }

    @Test
    fun neverExceedsTheBudget() {
        var scrolls = 0
        assertNull(
            scrollWithinBudget(3, { null }) {
                scrolls++
                true
            },
        )
        assertEquals(3, scrolls)
    }

    @Test
    fun stopsWhenTheContainerIsMissingWithoutOverflowingTheBudget() {
        var scrolls = 0
        assertNull(
            scrollWithinBudget(Int.MAX_VALUE, { null }) {
                scrolls++
                false
            },
        )
        assertEquals(1, scrolls)
    }

    @Test
    fun unexpectedScrollFailuresPropagate() {
        assertFailsWith<IllegalStateException> {
            scrollWithinBudget(3, { null }) { error("scroll failed") }
        }
    }

    @Test
    fun textReplacementVerification() {
        assertTrue(textReplaced("", "abc", "abc") { false })
        assertFalse(textReplaced("", "ab", "abc") { false })
        assertTrue(textReplaced("", "•••", "abc") { true })
        assertTrue(textReplaced("•••", "•••", "abc") { true })
        assertFalse(textReplaced("••", "••", "abc") { true })
        assertFalse(textReplaced("x", "", "abc") { true })
        assertTrue(textReplaced("x", "", "") { true })
    }

    @Test
    fun passwordDetectionRunsOnlyWhenTheTextDiffers() {
        var checks = 0
        assertTrue(textReplaced("", "abc", "abc") { checks++ >= 0 })
        assertFalse(textReplaced("same", "same", "abc") { checks++ >= 0 })
        assertFalse(textReplaced("x", "", "abc") { checks++ >= 0 })
        assertEquals(0, checks)
        assertTrue(textReplaced("", "•••", "abc") { checks++ >= 0 })
        assertEquals(1, checks)
    }

    @Test
    fun theScrollerIsResolvedOnceAndAgainOnlyAfterItGoesStale() {
        var resolves = 0
        val scrolled = mutableListOf<String>()
        val cache = ScrollerCache {
            resolves++
            "scroller $resolves"
        }
        repeat(3) { assertTrue(cache.scroll { scrolled += it }) }
        assertEquals(1, resolves)
        assertTrue(cache.scroll { throw StaleObjectException() })
        assertTrue(cache.scroll { scrolled += it })
        assertEquals(2, resolves)
        assertEquals(listOf("scroller 1", "scroller 1", "scroller 1", "scroller 2"), scrolled)
    }

    @Test
    fun aScrollerThatCannotBeResolvedEndsTheSearch() {
        var resolves = 0
        val cache = ScrollerCache<String> {
            resolves++
            null
        }
        assertFalse(cache.scroll { error("unexpected scroll") })
        assertFalse(cache.scroll { error("unexpected scroll") })
        assertEquals(2, resolves)
    }

    @Test
    fun otherScrollFailuresPropagate() {
        val cache = ScrollerCache { "scroller" }
        assertFailsWith<IllegalStateException> { cache.scroll { error("scroll failed") } }
    }

    @Test
    fun theLargestCandidateWinsAndEachAreaIsReadOnce() {
        val reads = mutableListOf<String>()
        val areas = mapOf("small" to 10L, "gone" to null, "large" to 50L, "tie" to 50L)
        val largest = largestBy(areas.keys.toList()) {
            reads += it
            areas.getValue(it)
        }
        assertEquals("large", largest)
        assertEquals(areas.keys.toList(), reads)
        assertNull(largestBy(listOf("gone")) { null })
        assertNull(largestBy(emptyList<String>()) { 1L })
    }
}
