package io.github.maniramezan.testcommons.device

import android.app.Notification
import android.app.NotificationManager
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.time.Duration

/** The notification's title, or `null` when it has none. */
public val StatusBarNotification.title: String?
    get() = notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()

/** The notification's body text as shown when collapsed, or `null` when it has none. */
public val StatusBarNotification.text: String?
    get() = notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()

/**
 * Waits for exactly one active notification of the instrumented app satisfying [predicate] and
 * returns it.
 *
 * Notifications post asynchronously, so one may not be active right after the app posts it. This
 * asks the system for the app's notifications without opening the shade, so it does not depend on
 * the shade's layout or language, and the result exposes the ID, tag, channel, and actions. To tap a
 * notification as a user would, open the shade with `UiDevice.openNotification()`.
 *
 * ```kotlin
 * val notification = waitForNotification { it.title == "Download complete" }
 * assertEquals("downloads", notification.notification.channelId)
 * ```
 *
 * Only the instrumented app's notifications are visible. From Android 13 the app needs the
 * `android.permission.POST_NOTIFICATIONS` runtime permission to post any; see [grantPermissions].
 *
 * @param timeout The nonnegative wait budget for at least one match.
 * @param pollInterval The pause between checks, at least one millisecond.
 * @param predicate Selects the notification.
 * @return The unique notification.
 * @throws IllegalArgumentException when [timeout] is negative or [pollInterval] is shorter than a millisecond.
 * @throws AssertionError when nothing matches in time or more than one notification matches.
 */
public fun waitForNotification(
    timeout: Duration = DefaultDeviceTimeout,
    pollInterval: Duration = DefaultPollInterval,
    predicate: (StatusBarNotification) -> Boolean,
): StatusBarNotification {
    var active = emptyList<StatusBarNotification>()
    var matches = emptyList<StatusBarNotification>()
    val found = pollNotifications(timeout, pollInterval) {
        active = it
        matches = it.filter(predicate)
        matches.isNotEmpty()
    }
    if (!found) {
        throw AssertionError("No notification matches after $timeout; active: ${active.map(::describeNotification)}")
    }
    return requireUnique(matches, "the notification predicate", timeout, ::describeNotification)
}

/**
 * Waits until no active notification of the instrumented app satisfies [predicate].
 *
 * Canceling is asynchronous, so a notification may stay active briefly after the app cancels it.
 * Only the instrumented app's notifications are visible.
 *
 * @param timeout The nonnegative wait budget.
 * @param pollInterval The pause between checks, at least one millisecond.
 * @param predicate Selects the notifications.
 * @throws IllegalArgumentException when [timeout] is negative or [pollInterval] is shorter than a millisecond.
 * @throws AssertionError when a notification still matches after [timeout].
 */
public fun waitUntilNotificationGone(
    timeout: Duration = DefaultDeviceTimeout,
    pollInterval: Duration = DefaultPollInterval,
    predicate: (StatusBarNotification) -> Boolean,
) {
    var matches = emptyList<StatusBarNotification>()
    val gone = pollNotifications(timeout, pollInterval) {
        matches = it.filter(predicate)
        matches.isEmpty()
    }
    if (!gone) {
        throw AssertionError("Notifications still match after $timeout: ${matches.map(::describeNotification)}")
    }
}

/** Checks [condition] on the instrumented app's active notifications until it holds or [timeout] passes. */
private fun pollNotifications(
    timeout: Duration,
    pollInterval: Duration,
    condition: (List<StatusBarNotification>) -> Boolean,
): Boolean {
    val manager = InstrumentationRegistry.getInstrumentation().targetContext
        .getSystemService(NotificationManager::class.java)
    return pollUntil(
        timeoutMillis = waitMillis(timeout),
        pollMillis = pollMillis(pollInterval),
        now = SystemClock::uptimeMillis,
        settle = {},
        pause = SystemClock::sleep,
    ) { condition(manager.activeNotifications.toList()) }
}

private fun describeNotification(posted: StatusBarNotification): String =
    "notification(id=${posted.id}, tag=${posted.tag}, channel=${posted.notification.channelId}, " +
        "title=${posted.title}, text=${posted.text})"

/**
 * Cancels the instrumented app's notifications and waits for the active list to empty.
 * Stop foreground services and other producers before clearing.
 *
 * @param timeout Maximum time to wait after requesting cancellation.
 * @throws IllegalArgumentException If [timeout] is negative.
 * @throws AssertionError If any notifications remain after [timeout].
 */
public fun clearNotifications(timeout: Duration = DefaultDeviceTimeout) {
    waitMillis(timeout)
    InstrumentationRegistry.getInstrumentation().targetContext
        .getSystemService(NotificationManager::class.java)
        .cancelAll()
    waitUntilNotificationGone(timeout) { true }
}
