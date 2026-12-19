package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Presses this node's center, holds for [hold], drags to the center of [to] over [duration], settles for
 * [settle], and releases.
 *
 * `swipe` starts moving at once, which reads as a scroll or a fling; holding first is what starts a
 * long-press drag, such as reordering a list item or picking up a drag-and-drop source. The default hold is
 * longer than the platform's long-press timeout.
 *
 * @param to The node whose center is the drop point.
 * @param duration The time spent moving.
 * @param hold The time held at the start before moving.
 * @param settle The pause at the drop point before release, so the drop registers with no fling velocity.
 * @return This interaction, for chaining.
 * @throws IllegalArgumentException when a duration is negative.
 */
public fun SemanticsNodeInteraction.dragWithHold(
    to: SemanticsNodeInteraction,
    duration: Duration = 500.milliseconds,
    hold: Duration = 600.milliseconds,
    settle: Duration = 200.milliseconds,
): SemanticsNodeInteraction {
    requireNonnegative(listOf(duration, hold, settle))
    val origin = fetchSemanticsNode("Failed to start dragWithHold.").boundsInRoot.topLeft
    val drop = to.fetchSemanticsNode("Failed to find the dragWithHold target.").boundsInRoot.center - origin
    return performTouchInput {
        down(center)
        advanceEventTime(hold.inWholeMilliseconds)
        moveSmoothly(center, drop, duration)
        advanceEventTime(settle.inWholeMilliseconds)
        up()
    }
}

/**
 * Swipes across this node toward its end edge, or its start edge, as a swipe-to-dismiss row expects.
 *
 * The end is the right in left-to-right layouts and the left in right-to-left layouts, read from the
 * node's own layout direction, so the same test dismisses a row in either direction.
 *
 * @param towardEnd Whether to swipe toward the end edge; `false` swipes toward the start edge.
 * @param duration The time spent swiping.
 * @return This interaction, for chaining.
 * @throws IllegalArgumentException when [duration] is negative.
 */
public fun SemanticsNodeInteraction.swipeToDismiss(
    towardEnd: Boolean = true,
    duration: Duration = 200.milliseconds,
): SemanticsNodeInteraction {
    requireNonnegative(listOf(duration))
    val rightToLeft =
        fetchSemanticsNode("Failed to swipe to dismiss.").layoutInfo.layoutDirection == LayoutDirection.Rtl
    val towardRight = towardEnd != rightToLeft
    return performTouchInput {
        val start = if (towardRight) centerLeft else centerRight
        val end = if (towardRight) centerRight else centerLeft
        down(start)
        moveSmoothly(start, end, duration)
        up()
    }
}

/**
 * Pulls this node down from its top edge to its bottom edge, then settles and releases, as a
 * pull-to-refresh container expects.
 *
 * Pass the scrolling list or the refresh container. The pull ends with a pause so the release carries no
 * fling velocity, which some refresh indicators would otherwise treat as a scroll.
 *
 * @param duration The time spent pulling.
 * @param settle The pause at the end of the pull before release.
 * @return This interaction, for chaining.
 * @throws IllegalArgumentException when a duration is negative.
 */
public fun SemanticsNodeInteraction.pullToRefresh(
    duration: Duration = 500.milliseconds,
    settle: Duration = 200.milliseconds,
): SemanticsNodeInteraction {
    requireNonnegative(listOf(duration, settle))
    return performTouchInput {
        down(topCenter)
        moveSmoothly(topCenter, bottomCenter, duration)
        advanceEventTime(settle.inWholeMilliseconds)
        up()
    }
}

private fun TouchInjectionScope.moveSmoothly(from: Offset, to: Offset, duration: Duration) {
    val millis = duration.inWholeMilliseconds
    val steps = (millis / eventPeriodMillis).toInt().coerceAtLeast(1)
    for (step in 1..steps) {
        moveTo(lerp(from, to, step.toFloat() / steps), delayMillis = millis / steps)
    }
}

private fun requireNonnegative(durations: List<Duration>) {
    require(durations.none { it.isNegative() }) { "durations must be nonnegative" }
}
