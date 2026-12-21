package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction

/**
 * Returns the largest scrollable node on [axis].
 *
 * Choosing by axis keeps a nested horizontal carousel from absorbing a vertical scroll, and
 * choosing by area picks the screen's main list. Scrolling through the returned node uses
 * semantics actions, which work even when a lazy list reports zero-size bounds.
 *
 * @param axis The axis the container scrolls along.
 * @return The container, pinned to the node found.
 * @throws IllegalStateException when the screen has no scrollable node on [axis].
 */
public fun SemanticsNodeInteractionsProvider.scrollContainer(
    axis: ScrollAxis = ScrollAxis.VERTICAL,
): SemanticsNodeInteraction = onPinnedNode(
    largestScrollContainer(axis).id,
    useUnmergedTree = true,
    label = "scroll container",
)

/**
 * Scrolls the largest container on [axis] by [fraction] of its root's size on that axis.
 *
 * @param axis The axis to scroll along.
 * @param forward Whether to scroll toward the end: down, or right in left-to-right layouts.
 * @param fraction The share of the viewport to scroll, from 0 (exclusive) to 1.
 * @throws IllegalArgumentException when [fraction] is outside (0, 1].
 * @throws IllegalStateException when no container scrolls on [axis], or its root has no size on it.
 */
public fun SemanticsNodeInteractionsProvider.scrollByViewport(
    axis: ScrollAxis = ScrollAxis.VERTICAL,
    forward: Boolean = true,
    fraction: Float = 0.8f,
) {
    require(fraction > 0f && fraction <= 1f) { "fraction must be in (0, 1]" }
    val container = largestScrollContainer(axis)
    val root = generateSequence(container.layoutInfo) { it.parentInfo }.last()
    val extent = when (axis) {
        ScrollAxis.VERTICAL -> root.height
        ScrollAxis.HORIZONTAL -> root.width
    }
    check(extent > 0) { "The root has no size to scroll by" }
    val delta = extent * fraction * if (forward) 1f else -1f
    onPinnedNode(container.id, useUnmergedTree = true, label = "scroll container")
        .performSemanticsAction(SemanticsActions.ScrollBy) { scrollBy ->
            val _ = when (axis) {
                ScrollAxis.VERTICAL -> scrollBy(0f, delta)
                ScrollAxis.HORIZONTAL -> scrollBy(delta, 0f)
            }
        }
}

/**
 * Scrolls a container until a node matching [target] is composed, and returns the target.
 *
 * Without [container], the innermost scrollable node already holding the target is used; when
 * the target is not composed yet, as with a far-away lazy-list item, the largest vertical
 * container from [scrollContainer] is searched instead.
 *
 * @param target Selects the node to reveal.
 * @param container The container to scroll, or `null` to choose one.
 * @param useUnmergedTree Whether to search the unmerged semantics tree for the target.
 * @return The revealed node.
 * @throws AssertionError when the container cannot scroll a node matching [target] into view.
 * @throws IllegalStateException when no container is given and the screen has no vertical scroll container.
 */
public fun SemanticsNodeInteractionsProvider.scrollToNode(
    target: SemanticsMatcher,
    container: SemanticsNodeInteraction? = null,
    useUnmergedTree: Boolean = false,
): SemanticsNodeInteraction {
    val scroller = container ?: run {
        val holder = onAllNodes(hasScrollToNodeAction() and hasAnyDescendant(target), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .minByOrNull { it.boundsInRoot.width * it.boundsInRoot.height }
        onPinnedNode(
            holder?.id ?: largestScrollContainer(ScrollAxis.VERTICAL).id,
            useUnmergedTree = true,
            label = "scroll container",
        )
    }
    scroller.performScrollToNode(target)
    return onNode(target, useUnmergedTree)
}

private fun SemanticsNodeInteractionsProvider.largestScrollContainer(axis: ScrollAxis): SemanticsNode {
    val range = when (axis) {
        ScrollAxis.VERTICAL -> SemanticsProperties.VerticalScrollAxisRange
        ScrollAxis.HORIZONTAL -> SemanticsProperties.HorizontalScrollAxisRange
    }
    return onAllNodes(SemanticsMatcher.keyIsDefined(range), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .filter { SemanticsActions.ScrollBy in it.config }
        .maxByOrNull { it.boundsInRoot.width * it.boundsInRoot.height }
        ?: error("No scrollable node on the current screen for the $axis axis")
}
