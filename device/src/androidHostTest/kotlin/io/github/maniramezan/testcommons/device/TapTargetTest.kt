package io.github.maniramezan.testcommons.device

import io.github.maniramezan.testcommons.Frame
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class TapTargetTest {
    @Test
    fun prefersClickableMatchesThenAncestors() {
        val button = element(text = "Container", isClickable = true)
        val label = element(text = "Save", clickableAncestor = button)
        val plain = element(text = "Plain")
        val clickable = element(text = "Direct", isClickable = true, clickableAncestor = button)
        val elements = listOf(button, label, plain, clickable)
        assertSame(button, findTapTarget(elements) { it.matches(text = "Save") })
        assertSame(plain, findTapTarget(elements) { it.matches(text = "Plain") })
        assertSame(clickable, findTapTarget(elements) { it.matches(text = "Direct") })
        assertNull(findTapTarget(elements) { it.matches(text = "Missing") })
        assertNull(findTapTarget(elements + label) { it.matches(text = "Save") })
    }

    @Test
    fun tapsTheCenterOfANonemptyFiniteFrame() {
        assertEquals(15 to 30, tapPoint(Frame(10f, 20f, 20f, 40f)))
        assertEquals(0 to 0, tapPoint(Frame(0f, 0f, 1f, 1f)))
        assertNull(tapPoint(Frame(10f, 10f, 10f, 20f)))
        assertNull(tapPoint(Frame(10f, 20f, 20f, 10f)))
        assertNull(tapPoint(Frame(0f, 0f, Float.POSITIVE_INFINITY, 10f)))
        assertNull(tapPoint(Frame(Float.NaN, 0f, 10f, 10f)))
    }
}
