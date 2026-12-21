package io.github.maniramezan.testcommons.device

import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import androidx.test.uiautomator.onElements
import io.github.maniramezan.testcommons.Frame
import kotlin.time.Duration

/**
 * Waits for exactly one object matching [selector] and returns it.
 *
 * Fails loudly when the selector is ambiguous, instead of acting on whichever match comes first.
 * Each check is a single search that collects every match.
 *
 * @param selector Selects the object.
 * @param timeout The nonnegative wait budget for at least one match.
 * @return The unique object.
 * @throws IllegalArgumentException when [timeout] is negative.
 * @throws AssertionError when nothing matches in time or more than one object matches.
 */
public fun UiDevice.uniqueObject(selector: BySelector, timeout: Duration = DefaultDeviceTimeout): UiObject2 {
    val matches = wait(Until.findObjects(selector), waitMillis(timeout)).orEmpty()
    return requireUnique(matches, "matching $selector", timeout, ::describe)
}

/**
 * Waits for exactly one accessibility node satisfying [predicate] and returns it, like
 * UiAutomator's `onElement` but failing when more than one node matches.
 *
 * Every window is searched, so the node may belong to another app or a system dialog. Each check
 * is a single search that collects every match.
 *
 * ```kotlin
 * device.uniqueElement { textAsString() == "Save" && isClickable }.click()
 * ```
 *
 * @param timeout The nonnegative wait budget for at least one match.
 * @param predicate Selects the node.
 * @return The unique node.
 * @throws IllegalArgumentException when [timeout] is negative.
 * @throws AssertionError when nothing matches in time or more than one node matches.
 */
public fun UiDevice.uniqueElement(
    timeout: Duration = DefaultDeviceTimeout,
    predicate: AccessibilityNodeInfo.() -> Boolean,
): UiObject2 {
    val matches = onElements(timeoutMs = waitMillis(timeout), block = predicate)
    return requireUnique(matches, "the predicate", timeout, ::describe)
}

/**
 * Returns the single item of [matches], or fails naming the [subject] searched for: none after
 * [timeout], or each match described by [describe].
 */
internal fun <T> requireUnique(matches: List<T>, subject: String, timeout: Duration, describe: (T) -> String): T {
    if (matches.isEmpty()) throw AssertionError("Nothing matches $subject after $timeout")
    return matches.singleOrNull() ?: throw AssertionError(
        "Expected one match for $subject but found ${matches.size}: " + matches.joinToString(transform = describe),
    )
}

/**
 * Waits until no object matches [selector].
 *
 * @param selector Selects the object.
 * @param timeout The nonnegative wait budget.
 * @throws IllegalArgumentException when [timeout] is negative.
 * @throws AssertionError when an object still matches after [timeout].
 */
public fun UiDevice.waitUntilGone(selector: BySelector, timeout: Duration = DefaultDeviceTimeout) {
    if (wait(Until.gone(selector), waitMillis(timeout)) != true) {
        throw AssertionError("An object still matches $selector after $timeout")
    }
}

/**
 * Replaces the text of the single field matching [selector] and verifies the result.
 *
 * Password fields report masked text, so for them this only verifies that the text changed. The
 * accessibility tree is read to detect a password field only when the text doesn't already match.
 *
 * @param selector Selects one editable field.
 * @param text The new contents.
 * @param timeout The nonnegative wait budget for the field to appear.
 * @throws IllegalArgumentException when [timeout] is negative.
 * @throws AssertionError when the field is ambiguous, missing, or holds different text afterward.
 */
public fun UiDevice.setTextVerified(
    selector: BySelector,
    text: String,
    timeout: Duration = DefaultDeviceTimeout,
) {
    val field = uniqueObject(selector, timeout)
    val before = field.text.orEmpty()
    field.click()
    field.text = text
    waitForIdle()
    // On API 26 the original handle keeps reporting the old text after a set, so read a fresh one.
    val after = (findObject(selector) ?: field).text.orEmpty()
    val isPassword by lazy(LazyThreadSafetyMode.NONE) { field.isPassword() }
    if (!textReplaced(before, after, text) { isPassword }) {
        throw AssertionError("Expected $selector to contain '${if (isPassword) "•".repeat(text.length) else text}'")
    }
}

/**
 * Scrolls until an object matching [target] is visible, within [maxScrolls] attempts.
 *
 * Scrolls [container] when given; otherwise the scrollable object with the largest visible area
 * when the first scroll is needed. The scroller is resolved once and kept for every attempt; one
 * that goes stale is looked up again on the next attempt. Checks before the first scroll and after
 * the last one, and makes no scrolls for a nonpositive budget. A missing container ends the search.
 * A scroll's event result does not end the search. Gestures stay 20% inside each container edge to
 * avoid system bars and app chrome.
 *
 * @param target Selects the object to reveal.
 * @param container Selects the object to scroll, or `null` to pick one.
 * @param direction The direction to scroll the content, such as [Direction.DOWN] to reveal content below.
 * @param maxScrolls The scroll budget.
 * @return The object, or `null` when it is not visible after the budget is used.
 */
public fun UiDevice.scrollUntilVisible(
    target: BySelector,
    container: BySelector? = null,
    direction: Direction = Direction.DOWN,
    maxScrolls: Int = 10,
): UiObject2? {
    val scroller = ScrollerCache {
        if (container != null) {
            findObject(container)
        } else {
            largestBy(findObjects(By.scrollable(true))) { candidate ->
                runCatching { candidate.visibleBounds }.getOrNull()?.let { it.width().toLong() * it.height() }
            }
        }
    }
    return scrollWithinBudget(
        maxScrolls = maxScrolls,
        findTarget = { findObject(target) },
        scroll = {
            val scrolled = scroller.scroll {
                it.setGestureMarginPercentage(0.2f)
                it.scroll(direction, 0.8f)
            }
            if (scrolled) waitForIdle()
            scrolled
        },
    )
}

/** Holds the object to scroll: resolved on first use, kept across attempts, and resolved again after it goes stale. */
internal class ScrollerCache<S : Any>(private val resolve: () -> S?) {
    private var current: S? = null

    /**
     * Runs [action] on the scroller. A [StaleObjectException] drops the scroller so the next call
     * resolves it again.
     *
     * @return `false` when no scroller can be resolved.
     */
    fun scroll(action: (S) -> Unit): Boolean {
        val scroller = current ?: resolve() ?: return false
        current = scroller
        try {
            action(scroller)
        } catch (_: StaleObjectException) {
            current = null
        }
        return true
    }
}

/** Returns the candidate with the largest [area], reading each area once and skipping candidates without one. */
internal fun <T : Any> largestBy(candidates: List<T>, area: (T) -> Long?): T? {
    var largest: T? = null
    var largestArea = Long.MIN_VALUE
    for (candidate in candidates) {
        val candidateArea = area(candidate) ?: continue
        if (largest == null || candidateArea > largestArea) {
            largest = candidate
            largestArea = candidateArea
        }
    }
    return largest
}

internal fun <T> scrollWithinBudget(maxScrolls: Int, findTarget: () -> T?, scroll: () -> Boolean): T? {
    findTarget()?.let { return it }
    repeat(maxScrolls.coerceAtLeast(0)) {
        if (!scroll()) return null
        findTarget()?.let { return it }
    }
    return null
}

/**
 * Returns whether a text replacement succeeded: exact text for plain fields; for password fields,
 * which report masks, nonempty content that either changed or has the expected length (a
 * mask of the same length as the previous value is indistinguishable from no change). [isPassword]
 * is read only when the text differs from [expected] and the content could match.
 */
internal fun textReplaced(before: String, after: String, expected: String, isPassword: () -> Boolean): Boolean =
    after == expected ||
        (
            expected.isNotEmpty() &&
                after.isNotEmpty() &&
                (after != before || after.length == expected.length) &&
                isPassword()
            )

private fun UiObject2.isPassword(): Boolean {
    val bounds = runCatching { visibleBounds }.getOrNull() ?: return false
    val frame = Frame(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat())
    val packageName = runCatching { applicationPackage }.getOrNull()
    return AccessibilitySnapshot.capture(packageName = packageName).any { it.isPassword && it.frame == frame }
}

private fun describe(element: UiObject2): String =
    runCatching {
        "${element.className}(id=${element.resourceName}, text=${element.text}, desc=${element.contentDescription})"
    }
        .getOrDefault("<stale>")
