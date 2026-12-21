package io.github.maniramezan.testcommons

import kotlin.math.abs

/**
 * Layout checks over [Frame]s in one coordinate space.
 *
 * Every check rejects unusable frames: empty, inverted, or nonfinite ones never match.
 *
 * Negative and nonfinite tolerances never match, and a zero tolerance asks for an exact result.
 * A positive tolerance is inclusive in [contains] and exclusive in [horizontallyAligned].
 * Tolerances are compared in double precision, so boundaries behave the same on every target.
 */
public object FrameGeometry {
    /**
     * Returns whether [frame] has finite edges and a positive width and height that fit in a `Float`.
     *
     * The answer is the same on every target, including JS, where `Float` arithmetic keeps double
     * precision and so [Frame.width] can exceed `Float.MAX_VALUE` without becoming infinite.
     *
     * @param frame The frame to validate.
     * @return `true` when the frame can take part in layout checks.
     */
    public fun isUsable(frame: Frame): Boolean =
        frame.left.isFinite() &&
            frame.top.isFinite() &&
            frame.right.isFinite() &&
            frame.bottom.isFinite() &&
            hasUsableSpan(frame.left, frame.right) &&
            hasUsableSpan(frame.top, frame.bottom)

    private fun hasUsableSpan(start: Float, end: Float): Boolean {
        val span = end.toDouble() - start.toDouble()
        return span > 0 && span <= Float.MAX_VALUE
    }

    private fun isUsableTolerance(tolerance: Float): Boolean = tolerance.isFinite() && tolerance >= 0

    private fun horizontalCenter(frame: Frame): Double = (frame.left.toDouble() + frame.right.toDouble()) / 2

    /**
     * Returns whether [child] lies within [container], grown by [tolerance] on every side.
     *
     * @param child The inner frame.
     * @param container The outer frame.
     * @param tolerance A finite, nonnegative, inclusive allowance for rounding; zero allows no overhang.
     * @return `true` when both frames are usable and the child fits.
     */
    public fun contains(child: Frame, container: Frame, tolerance: Float = 0f): Boolean {
        if (!isUsable(child) || !isUsable(container) || !isUsableTolerance(tolerance)) return false
        val allowance = tolerance.toDouble()
        return container.left.toDouble() - child.left.toDouble() <= allowance &&
            container.top.toDouble() - child.top.toDouble() <= allowance &&
            child.right.toDouble() - container.right.toDouble() <= allowance &&
            child.bottom.toDouble() - container.bottom.toDouble() <= allowance
    }

    /**
     * Returns whether two frames share a region of positive area; touching edges do not overlap.
     *
     * @param first One frame.
     * @param second The other frame.
     * @return `true` when both frames are usable and intersect.
     */
    public fun overlaps(first: Frame, second: Frame): Boolean =
        isUsable(first) &&
            isUsable(second) &&
            maxOf(first.left, second.left) < minOf(first.right, second.right) &&
            maxOf(first.top, second.top) < minOf(first.bottom, second.bottom)

    /**
     * Returns whether two frames' horizontal centers are equal or differ by less than [tolerance].
     *
     * @param first One frame.
     * @param second The other frame.
     * @param tolerance A finite, nonnegative, exclusive tolerance; zero requires equal centers.
     * @return `true` when both frames are usable and centered on the same vertical line.
     */
    public fun horizontallyAligned(first: Frame, second: Frame, tolerance: Float = 1f): Boolean {
        if (!isUsable(first) || !isUsable(second) || !isUsableTolerance(tolerance)) return false
        val distance = abs(horizontalCenter(first) - horizontalCenter(second))
        return distance == 0.0 || distance < tolerance.toDouble()
    }

    /**
     * Returns the horizontal distance between two frames, or zero when they overlap horizontally.
     *
     * @param first One frame.
     * @param second The other frame.
     * @return The gap, or `null` when either frame is unusable.
     */
    public fun horizontalGap(first: Frame, second: Frame): Float? {
        if (!isUsable(first) || !isUsable(second)) return null
        return maxOf(0f, maxOf(first.left, second.left) - minOf(first.right, second.right))
    }
}
