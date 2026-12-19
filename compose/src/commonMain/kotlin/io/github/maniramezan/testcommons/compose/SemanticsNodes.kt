package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.layout.LayoutInfo
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider

/** Fetches every node matching [matcher] in one pass over the tree; no root is not an error. */
internal fun SemanticsNodeInteractionsProvider.fetchAll(
    matcher: SemanticsMatcher,
    useUnmergedTree: Boolean,
): List<SemanticsNode> = onAllNodes(matcher, useUnmergedTree).fetchSemanticsNodes(atLeastOneRootRequired = false)

/** Returns an interaction pinned to the node with [id], so other nodes that start matching cannot redirect it. */
internal fun SemanticsNodeInteractionsProvider.onPinnedNode(
    id: Int,
    useUnmergedTree: Boolean,
    label: String = "node",
): SemanticsNodeInteraction = onNode(SemanticsMatcher("$label id=$id") { it.id == id }, useUnmergedTree)

/**
 * Whether the node is displayed, judged from an already fetched node so a wait costs one fetch per poll.
 *
 * It follows `SemanticsNodeInteraction.isDisplayed()`: the node and all its layout ancestors are placed,
 * its clipped bounds have area, and they overlap the visible part of its root.
 */
internal fun SemanticsNode.isVisibleOnScreen(): Boolean {
    var layout: LayoutInfo = layoutInfo
    while (true) {
        if (!layout.isPlaced) return false
        layout = layout.parentInfo ?: break
    }
    val bounds = boundsInRoot
    if (bounds.width <= 0f || bounds.height <= 0f) return false
    if (!overlapsVisibleRoot(layout)) return false
    val inWindow = boundsInWindow
    return inWindow.width > 0f && inWindow.height > 0f
}

/** Whether the node's bounds overlap the visible part of the root it belongs to, whose layout is [rootLayout]. */
internal expect fun SemanticsNode.overlapsVisibleRoot(rootLayout: LayoutInfo): Boolean
