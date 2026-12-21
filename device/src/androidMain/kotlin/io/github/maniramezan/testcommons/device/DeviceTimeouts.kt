package io.github.maniramezan.testcommons.device

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** The default wait budget of the device helpers: five seconds. */
public val DefaultDeviceTimeout: Duration = 5.seconds

/** The default pause between checks of the Espresso waits: 50 milliseconds. */
public val DefaultPollInterval: Duration = 50.milliseconds

/** Returns [timeout] in whole milliseconds, rejecting a negative budget. */
internal fun waitMillis(timeout: Duration): Long {
    require(!timeout.isNegative()) { "timeout must be nonnegative" }
    return timeout.inWholeMilliseconds
}

/** Returns [pollInterval] in whole milliseconds, rejecting an interval shorter than one millisecond. */
internal fun pollMillis(pollInterval: Duration): Long {
    require(pollInterval.inWholeMilliseconds >= 1) { "pollInterval must be at least one millisecond" }
    return pollInterval.inWholeMilliseconds
}

/**
 * Checks [condition] after each [settle] until it holds or [timeoutMillis] passes on [now], pausing
 * [pollMillis] between checks but never past the deadline, so the last check happens at the deadline.
 *
 * @return Whether [condition] held in time.
 */
internal fun pollUntil(
    timeoutMillis: Long,
    pollMillis: Long,
    now: () -> Long,
    settle: () -> Unit,
    pause: (Long) -> Unit,
    condition: () -> Boolean,
): Boolean {
    val deadline = now() + timeoutMillis
    while (true) {
        settle()
        if (condition()) return true
        val remaining = deadline - now()
        if (remaining <= 0) return false
        pause(minOf(pollMillis, remaining))
    }
}
