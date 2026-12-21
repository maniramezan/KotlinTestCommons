package io.github.maniramezan.testcommons.device

import androidx.test.uiautomator.UiDevice
import io.github.maniramezan.testcommons.Frame

/**
 * Returns the element to tap for the single element matching [predicate].
 *
 * Prefers the match itself when it is clickable, then its nearest clickable ancestor, and
 * falls back to the match. Compose often splits a button into sibling semantics nodes where
 * the one carrying the text is not the clickable one, so tapping the raw match can miss.
 * Tap the result with [tap].
 *
 * @param elements A snapshot from [AccessibilitySnapshot.capture].
 * @param predicate Selects the element, for example `{ it.matches(text = "Save") }`.
 * @return The element to tap, or `null` when no element or more than one element matches.
 */
public fun findTapTarget(
    elements: List<AccessibilityElement>,
    predicate: (AccessibilityElement) -> Boolean,
): AccessibilityElement? {
    val match = elements.filter(predicate).singleOrNull() ?: return null
    return when {
        match.isClickable -> match
        else -> match.clickableAncestor ?: match
    }
}

/**
 * Taps the center of [element]'s frame, as it was when the snapshot was taken.
 *
 * ```kotlin
 * val save = findTapTarget(AccessibilitySnapshot.capture(packageName)) { it.matches(text = "Save") }
 * assertTrue(device.tap(checkNotNull(save)))
 * ```
 *
 * @param element An element from [AccessibilitySnapshot.capture], usually from [findTapTarget].
 * @return `true` when the tap was injected; `false` when the frame is empty or not finite, or the
 *   system rejected the tap.
 */
public fun UiDevice.tap(element: AccessibilityElement): Boolean {
    val (x, y) = tapPoint(element.frame) ?: return false
    return click(x, y)
}

/** Returns the center of [frame] in whole pixels, or `null` when the frame is empty or not finite. */
internal fun tapPoint(frame: Frame): Pair<Int, Int>? {
    val finite = frame.left.isFinite() && frame.top.isFinite() && frame.right.isFinite() && frame.bottom.isFinite()
    if (!finite || frame.width <= 0f || frame.height <= 0f) return null
    return frame.centerX.toInt() to frame.centerY.toInt()
}
