package io.github.maniramezan.testcommons.device

import android.accessibilityservice.AccessibilityService
import android.app.UiAutomation
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityWindowInfo
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** The interval between injected drag moves, in milliseconds. */
private const val MOVE_INTERVAL_MILLIS = 10L

/**
 * Performs a real drag: presses at the origin, holds for [hold], moves to the destination
 * over [duration], settles for [settle], and releases.
 *
 * `UiDevice.drag` and `swipe` start moving immediately, which reads as a fling; a hold is what
 * puts reorderable lists and drag-and-drop targets into their drag state. The default hold is one
 * and a half times the device's long-press timeout, which follows the "Touch & hold delay"
 * accessibility setting: 600 ms with stock settings, before the 500 ms move and 200 ms settle.
 * When an event is rejected the gesture is cancelled, so the pointer is never left pressed.
 *
 * @param fromX The start x coordinate, in screen pixels.
 * @param fromY The start y coordinate, in screen pixels.
 * @param toX The end x coordinate, in screen pixels.
 * @param toY The end y coordinate, in screen pixels.
 * @param duration The time spent moving.
 * @param hold The time held at the origin before moving; it must exceed the long-press timeout.
 * @param settle The pause at the destination before release, so drop targets register the drag's end.
 * @param uiAutomation The automation connection that injects events.
 * @return `true` when every event was injected.
 * @throws IllegalArgumentException when a duration is negative.
 */
public fun UiDevice.dragWithHold(
    fromX: Int,
    fromY: Int,
    toX: Int,
    toY: Int,
    duration: Duration = 500.milliseconds,
    hold: Duration = dragHold(ViewConfiguration.getLongPressTimeout()),
    settle: Duration = 200.milliseconds,
    uiAutomation: UiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation,
): Boolean {
    require(!duration.isNegative() && !hold.isNegative() && !settle.isNegative()) { "durations must be nonnegative" }
    val downTime = SystemClock.uptimeMillis()
    if (!uiAutomation.inject(MotionEvent.ACTION_DOWN, downTime, fromX.toFloat(), fromY.toFloat())) return false
    var lastX = fromX.toFloat()
    var lastY = fromY.toFloat()
    val released = try {
        if (hold > Duration.ZERO) SystemClock.sleep(hold.inWholeMilliseconds)
        var injected = true
        for ((x, y) in dragPath(fromX, fromY, toX, toY, moveSteps(duration.inWholeMilliseconds))) {
            if (!uiAutomation.inject(MotionEvent.ACTION_MOVE, downTime, x, y)) {
                injected = false
                break
            }
            lastX = x
            lastY = y
            SystemClock.sleep(MOVE_INTERVAL_MILLIS)
        }
        if (injected) {
            SystemClock.sleep(settle.inWholeMilliseconds)
            uiAutomation.inject(MotionEvent.ACTION_UP, downTime, toX.toFloat(), toY.toFloat())
        } else {
            false
        }
    } finally {
        waitForIdle()
    }
    if (!released) {
        val _ = uiAutomation.inject(MotionEvent.ACTION_CANCEL, downTime, lastX, lastY)
    }
    return released
}

/**
 * Navigates back and reports whether the system accepted the action.
 *
 * `UiDevice.pressBack()` reports failure when no content-change event follows within about a
 * second, which Compose navigation often doesn't emit, so a successful back can read as a
 * failure. This dispatches the global back action and falls back to the back key.
 *
 * @param uiAutomation The automation connection that dispatches the action.
 * @return `true` when back was dispatched.
 */
public fun UiDevice.pressBackReliably(
    uiAutomation: UiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation,
): Boolean {
    waitForIdle()
    val dispatched = runCatching { uiAutomation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK) }
        .getOrDefault(false)
    if (dispatched) {
        waitForIdle()
        return true
    }
    return pressKeyCode(KeyEvent.KEYCODE_BACK)
}

/**
 * Returns whether the on-screen keyboard is shown, from the window list rather than shell output.
 *
 * Enables interactive-window retrieval, which stays on for the rest of the test process.
 *
 * @param uiAutomation The automation connection that lists the windows.
 * @return `true` when an input method window is on screen.
 */
public fun UiDevice.isKeyboardVisible(
    uiAutomation: UiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation,
): Boolean {
    enableInteractiveWindows(uiAutomation)
    val windows = runCatching { uiAutomation.windows }.getOrNull().orEmpty()
    try {
        return hasInputMethodWindow(windows.map { it.type })
    } finally {
        @Suppress("DEPRECATION")
        for (window in windows) {
            val _ = runCatching { window.recycle() }
        }
    }
}

/** Returns whether any of the [windowTypes] is an input method window. */
internal fun hasInputMethodWindow(windowTypes: List<Int>): Boolean =
    windowTypes.any { it == AccessibilityWindowInfo.TYPE_INPUT_METHOD }

/** Returns the hold that starts a drag on a device whose long-press timeout is [longPressTimeoutMillis]. */
internal fun dragHold(longPressTimeoutMillis: Int): Duration = (longPressTimeoutMillis * 3L / 2).milliseconds

/** Returns the number of move events for a drag lasting [durationMillis]; at least one. */
internal fun moveSteps(durationMillis: Long): Int = (durationMillis / MOVE_INTERVAL_MILLIS).toInt().coerceAtLeast(1)

/** Returns evenly spaced points after the start, ending exactly at the destination. */
internal fun dragPath(fromX: Int, fromY: Int, toX: Int, toY: Int, steps: Int): List<Pair<Float, Float>> =
    (1..steps).map { step ->
        val progress = step.toFloat() / steps
        (fromX + (toX - fromX) * progress) to (fromY + (toY - fromY) * progress)
    }

private fun UiAutomation.inject(action: Int, downTime: Long, x: Float, y: Float): Boolean {
    val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0)
    // Injection is rejected unless the event claims a touchscreen source.
    event.source = InputDevice.SOURCE_TOUCHSCREEN
    return try {
        injectInputEvent(event, true)
    } finally {
        event.recycle()
    }
}
