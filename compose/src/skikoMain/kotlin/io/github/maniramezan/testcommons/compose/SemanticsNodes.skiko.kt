package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutInfo
import androidx.compose.ui.semantics.SemanticsNode

/**
 * The Skiko check compares the node with its root's bounds. Compose's own check uses the root's bounds
 * in the window clipped to the window, which are the same for content that fills its window.
 */
internal actual fun SemanticsNode.overlapsVisibleRoot(rootLayout: LayoutInfo): Boolean {
    val root = Rect(0f, 0f, rootLayout.width.toFloat(), rootLayout.height.toFloat())
    return !boundsInRoot.intersect(root).isEmpty
}
