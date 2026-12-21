package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeTestRule
import kotlin.time.Duration

/**
 * Waits until at least one node matches [candidates] and exactly [expected] of the matching nodes are
 * selected.
 *
 * The JUnit 4 rule counterpart of [androidx.compose.ui.test.ComposeUiTest.assertSelectedCount]. Use
 * [selectedCount] on the rule to read the count without waiting.
 *
 * @param candidates Selects the nodes to count, for example a descendant of one container.
 * @param expected How many candidates must be selected; nonnegative.
 * @param timeout The nonnegative wait budget.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @throws AssertionError when the count does not reach [expected] in time, or no node matches; its cause is the
 *   underlying `ComposeTimeoutException`.
 * @throws IllegalArgumentException when [expected] or [timeout] is negative.
 */
public fun ComposeTestRule.assertSelectedCount(
    candidates: SemanticsMatcher,
    expected: Int,
    timeout: Duration = DefaultUiTimeout,
    useUnmergedTree: Boolean = false,
) {
    awaitSelectedCount(this, { d, t, c -> waitUntil(d, t, c) }, candidates, expected, timeout, useUnmergedTree)
}
