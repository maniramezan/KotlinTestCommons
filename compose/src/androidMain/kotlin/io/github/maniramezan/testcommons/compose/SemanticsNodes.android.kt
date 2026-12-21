package io.github.maniramezan.testcommons.compose

import android.view.View
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutInfo
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode

/**
 * The Android check mirrors Compose's: the hosting view and its ancestors are visible, and the node's
 * bounds in the window overlap the part of the view that is visible on screen.
 */
internal actual fun SemanticsNode.overlapsVisibleRoot(rootLayout: LayoutInfo): Boolean {
    val view = (root as? ViewRootForTest)?.view ?: return false
    if (!view.isEffectivelyVisible()) return false
    val visible = android.graphics.Rect()
    if (!view.getGlobalVisibleRect(visible)) return false
    val location = IntArray(2)
    view.getLocationInWindow(location)
    val inWindow = boundsInRoot.translate(Offset(location[0].toFloat(), location[1].toFloat()))
    val visibleRect =
        Rect(visible.left.toFloat(), visible.top.toFloat(), visible.right.toFloat(), visible.bottom.toFloat())
    return !inWindow.intersect(visibleRect).isEmpty
}

private fun View.isEffectivelyVisible(): Boolean {
    var current: View? = this
    while (current != null) {
        if (current.visibility != View.VISIBLE) return false
        current = current.parent as? View
    }
    return true
}
