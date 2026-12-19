package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import kotlin.time.Duration

/**
 * Counts the nodes matching [candidates] whose `Selected` semantics property is `true`.
 *
 * A node that reports no selected state, or reports `false`, is not counted. The count is of nodes as
 * the semantics tree holds them: nothing is merged or de-duplicated, so choose a matcher that names
 * the selectable items.
 *
 * @param candidates Selects the nodes to inspect, for example a descendant of one container.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @return How many candidates are selected.
 */
public fun SemanticsNodeInteractionsProvider.selectedCount(
    candidates: SemanticsMatcher,
    useUnmergedTree: Boolean = false,
): Int = countNodes(candidates and isSelectedNode, useUnmergedTree)

/**
 * Waits until at least one node matches [candidates] and exactly [expected] of the matching nodes are
 * selected.
 *
 * No candidates is never a pass, even for an [expected] of zero: it means the screen has not shown
 * the items yet, so "nothing is selected" would hold for the wrong reason. Both conditions share the
 * one [timeout] budget.
 *
 * @param candidates Selects the nodes to count, for example a descendant of one container.
 * @param expected How many candidates must be selected; nonnegative.
 * @param timeout The nonnegative wait budget.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @throws AssertionError when the count does not reach [expected] in time, or no node matches; its cause is the
 *   underlying `ComposeTimeoutException`.
 * @throws IllegalArgumentException when [expected] or [timeout] is negative.
 */
public fun ComposeUiTest.assertSelectedCount(
    candidates: SemanticsMatcher,
    expected: Int,
    timeout: Duration = DefaultUiTimeout,
    useUnmergedTree: Boolean = false,
) {
    awaitSelectedCount(this, { d, t, c -> waitUntil(d, t, c) }, candidates, expected, timeout, useUnmergedTree)
}

internal fun awaitSelectedCount(
    provider: SemanticsNodeInteractionsProvider,
    waitUntil: WaitUntil,
    candidates: SemanticsMatcher,
    expected: Int,
    timeout: Duration,
    useUnmergedTree: Boolean,
) {
    require(expected >= 0) { "expected must be nonnegative, was $expected" }
    val budget = waitMillis(timeout)
    try {
        waitUntil("$expected node(s) matching ${candidates.description} are selected", budget) {
            selectedCountReached(
                candidates = provider.countNodes(candidates, useUnmergedTree),
                selected = provider.selectedCount(candidates, useUnmergedTree),
                expected = expected,
            )
        }
    } catch (timeout: ComposeTimeoutException) {
        throw AssertionError(
            selectedCountFailure(
                description = candidates.description,
                expected = expected,
                candidates = provider.countNodes(candidates, useUnmergedTree),
                selected = provider.selectedCount(candidates, useUnmergedTree),
                timeoutMillis = budget,
            ),
            timeout,
        )
    }
}

internal fun selectedCountReached(candidates: Int, selected: Int, expected: Int): Boolean =
    candidates > 0 && selected == expected

internal fun selectedCountFailure(
    description: String,
    expected: Int,
    candidates: Int,
    selected: Int,
    timeoutMillis: Long,
): String =
    if (candidates == 0) {
        "Expected $expected selected node(s) matching $description, but no node matches it after " +
            "${timeoutMillis}ms, so there is nothing to count"
    } else {
        "Expected $expected selected node(s) matching $description, but $selected of $candidates " +
            "candidates are selected after ${timeoutMillis}ms"
    }

private val isSelectedNode: SemanticsMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)

private fun SemanticsNodeInteractionsProvider.countNodes(
    matcher: SemanticsMatcher,
    useUnmergedTree: Boolean,
): Int = onAllNodes(matcher, useUnmergedTree).fetchSemanticsNodes(atLeastOneRootRequired = false).size
