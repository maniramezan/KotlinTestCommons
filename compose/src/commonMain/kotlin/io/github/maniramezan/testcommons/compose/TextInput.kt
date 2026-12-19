package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextReplacement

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
    val nodes = onAllNodes(matcher, useUnmergedTree).fetchSemanticsNodes()
    val oneInput = nodes.size > 1 && nodes.count { SemanticsActions.SetText in it.config } == 1
    return onNode(if (oneInput) matcher and hasSetTextAction() else matcher, useUnmergedTree)
}

/**
 * Replaces the node's text and asserts the field now holds exactly [text].
 *
 * Catches fields that reformat or reject input, which a plain `performTextReplacement` hides.
 * Password fields report their obscured text, so verify those through app state instead.
 *
 * @param text The new contents.
 * @return This interaction, for chaining.
 * @throws AssertionError when the field's text differs after replacement.
 */
public fun SemanticsNodeInteraction.replaceTextVerified(text: String): SemanticsNodeInteraction {
    performTextReplacement(text)
    val actual = fetchSemanticsNode().config.getOrElseNullable(SemanticsProperties.EditableText) { null }?.text
    if (actual != text) throw AssertionError("Expected the field to contain '$text' but it contains '$actual'")
    return this
}
