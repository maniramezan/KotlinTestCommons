package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasSetTextAction

/**
 * Finds the node of [matcher] that takes text: its single node, or among several nodes the one
 * with a set-text action.
 *
 * A test tag can name more than the field itself: a search bar's leading icon or a labelled
 * container may carry the field's tag, so the field's own tag matches several nodes. When exactly
 * one of them takes text, that one is returned. Any other multiple match returns the matcher's own
 * node, so acting on it fails as an ambiguous match does instead of picking one.
 *
 * @param matcher The matcher for the field, such as a test tag.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @return The node interaction to enter text into.
 */
public fun SemanticsNodeInteractionsProvider.onTextInputNode(
    matcher: SemanticsMatcher,
    useUnmergedTree: Boolean = false,
): SemanticsNodeInteraction {
    val inputs = matcher and hasSetTextAction()

    fun count(of: SemanticsMatcher) = onAllNodes(of, useUnmergedTree).fetchSemanticsNodes().size

    val oneInput = count(matcher) > 1 && count(inputs) == 1
    return onNode(if (oneInput) inputs else matcher, useUnmergedTree)
}
