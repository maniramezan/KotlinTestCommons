package io.github.maniramezan.testcommons.compose

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SelectedCountLogicTest {
    @Test
    fun reachedOnlyWithCandidatesAndAnEqualCount() {
        assertTrue(selectedCountReached(candidates = 3, selected = 2, expected = 2))
        assertTrue(selectedCountReached(candidates = 3, selected = 0, expected = 0))
        assertFalse(selectedCountReached(candidates = 3, selected = 1, expected = 2))
        assertFalse(selectedCountReached(candidates = 3, selected = 3, expected = 0))
    }

    @Test
    fun noCandidatesIsNeverReachedEvenForZero() {
        assertFalse(selectedCountReached(candidates = 0, selected = 0, expected = 0))
    }

    @Test
    fun mismatchMessageNamesTheCounts() {
        assertEquals(
            "Expected 0 selected node(s) matching (tag), but 1 of 31 candidates are selected after 5000ms",
            selectedCountFailure("(tag)", expected = 0, candidates = 31, selected = 1, timeoutMillis = 5000),
        )
    }

    @Test
    fun missingCandidatesMessageSaysThereIsNothingToCount() {
        assertEquals(
            "Expected 0 selected node(s) matching (tag), but no node matches it after 250ms, " +
                "so there is nothing to count",
            selectedCountFailure("(tag)", expected = 0, candidates = 0, selected = 0, timeoutMillis = 250),
        )
    }
}
