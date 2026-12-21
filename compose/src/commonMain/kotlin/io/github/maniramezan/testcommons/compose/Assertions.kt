package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isHiddenFromAccessibility
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The minimum touch target from the Material accessibility guidelines. */
public val MinimumTouchTargetSize: Dp = 48.dp

private val SizeTolerance = 0.5.dp

/**
 * Asserts the node can be touched across at least [minSize] in width and height.
 *
 * By default it measures the touch bounds, which Compose expands around a small clickable node up to the
 * platform's minimum touch target, so a 24 dp icon button with a 48 dp hit area passes. Pass
 * `useTouchBounds = false` to require the layout itself to be that large.
 *
 * @param minSize The minimum width and height.
 * @param useTouchBounds Whether to measure the touch bounds (`true`) or the unclipped layout bounds.
 * @return This interaction, for chaining.
 * @throws AssertionError when either dimension is smaller than [minSize], allowing 0.5 dp for rounding.
 */
public fun SemanticsNodeInteraction.assertMinimumTouchTarget(
    minSize: Dp = MinimumTouchTargetSize,
    useTouchBounds: Boolean = true,
): SemanticsNodeInteraction {
    if (!useTouchBounds) return assertWidthIsAtLeast(minSize).assertHeightIsAtLeast(minSize)
    val node = fetchSemanticsNode("Failed to measure the touch target.")
    val bounds = node.touchBoundsInRoot
    val (width, height) = with(node.layoutInfo.density) { bounds.width.toDp() to bounds.height.toDp() }
    if (width + SizeTolerance < minSize || height + SizeTolerance < minSize) {
        throw AssertionError("Expected a touch target of at least $minSize x $minSize but found $width x $height")
    }
    return this
}

/**
 * Asserts that every clickable node a screen reader can reach has a spoken label: a content description,
 * text, or editable text that is not blank.
 *
 * Run it once per screen state to catch icon buttons and image tiles that would be announced only as
 * "button". Nodes hidden from accessibility are skipped. The merged tree is what screen readers read, so a
 * clickable row labelled by its child text passes there; the unmerged tree checks each clickable node on
 * its own.
 *
 * @param useUnmergedTree Whether to check the unmerged semantics tree.
 * @throws AssertionError listing the test tag, role, and bounds of every unlabelled clickable node.
 */
public fun SemanticsNodeInteractionsProvider.assertClickableNodesLabelled(useUnmergedTree: Boolean = false) {
    val unlabelled = onAllNodes(hasClickAction() and !isHiddenFromAccessibility(), useUnmergedTree)
        .fetchSemanticsNodes()
        .filterNot { it.hasSpokenLabel() }
    if (unlabelled.isNotEmpty()) {
        val details = unlabelled.joinToString(separator = "\n") { node ->
            val tag = node.config.getOrNull(SemanticsProperties.TestTag) ?: "-"
            val role = node.config.getOrNull(SemanticsProperties.Role)?.toString() ?: "-"
            "- id=${node.id} tag=$tag role=$role bounds=${node.boundsInRoot}"
        }
        throw AssertionError("${unlabelled.size} clickable node(s) have no content description or text:\n$details")
    }
}

private fun SemanticsNode.hasSpokenLabel(): Boolean {
    val descriptions = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    val texts = config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    val editable = config.getOrNull(SemanticsProperties.EditableText)?.text
    return (descriptions + texts + listOfNotNull(editable)).any { it.isNotBlank() }
}
