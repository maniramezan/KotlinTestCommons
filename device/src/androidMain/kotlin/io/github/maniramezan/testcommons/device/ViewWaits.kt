package io.github.maniramezan.testcommons.device

import android.os.SystemClock
import android.view.View
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.PerformException
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import androidx.test.espresso.util.HumanReadables
import androidx.test.espresso.util.TreeIterables
import org.hamcrest.Matcher
import java.util.concurrent.TimeoutException
import kotlin.time.Duration

/**
 * Waits until a view matching [matcher] is displayed.
 *
 * The main thread keeps running between checks, so the app makes progress while the test waits.
 * The hierarchy is checked once more at the deadline.
 *
 * @param matcher Selects the view.
 * @param timeout The nonnegative wait budget.
 * @param pollInterval The pause between checks, at least one millisecond.
 * @throws IllegalArgumentException when [timeout] is negative or [pollInterval] is shorter than a millisecond.
 * @throws PerformException when no matching view is displayed in time.
 */
public fun waitUntilDisplayed(
    matcher: Matcher<View>,
    timeout: Duration = DefaultDeviceTimeout,
    pollInterval: Duration = DefaultPollInterval,
) {
    onView(isRoot()).perform(waitForView(matcher, timeout, pollInterval, displayed = true))
}

/**
 * Waits until no view matching [matcher] is displayed; matching views that are hidden or off
 * screen count as gone.
 *
 * The main thread keeps running between checks, so the app makes progress while the test waits.
 * The hierarchy is checked once more at the deadline.
 *
 * @param matcher Selects the view.
 * @param timeout The nonnegative wait budget.
 * @param pollInterval The pause between checks, at least one millisecond.
 * @throws IllegalArgumentException when [timeout] is negative or [pollInterval] is shorter than a millisecond.
 * @throws PerformException when a matching view is still displayed.
 */
public fun waitUntilGone(
    matcher: Matcher<View>,
    timeout: Duration = DefaultDeviceTimeout,
    pollInterval: Duration = DefaultPollInterval,
) {
    onView(isRoot()).perform(waitForView(matcher, timeout, pollInterval, displayed = false))
}

/**
 * Returns an action, performed on the root view, that waits until a view matching [matcher] is
 * displayed ([displayed] `true`) or until none is ([displayed] `false`).
 */
internal fun waitForView(
    matcher: Matcher<View>,
    timeout: Duration,
    pollInterval: Duration,
    displayed: Boolean,
): ViewAction {
    val timeoutMillis = waitMillis(timeout)
    val intervalMillis = pollMillis(pollInterval)
    val isShown = isDisplayed()
    val description = if (displayed) {
        "wait up to $timeout for a displayed view matching $matcher"
    } else {
        "wait up to $timeout for no displayed view matching $matcher"
    }
    return object : ViewAction {
        override fun getConstraints(): Matcher<View> = isRoot()

        override fun getDescription(): String = description

        override fun perform(uiController: UiController, view: View) {
            val met = pollUntil(
                timeoutMillis = timeoutMillis,
                pollMillis = intervalMillis,
                now = SystemClock::uptimeMillis,
                settle = uiController::loopMainThreadUntilIdle,
                pause = uiController::loopMainThreadForAtLeast,
            ) {
                val found = TreeIterables.breadthFirstViewTraversal(view).any {
                    matcher.matches(it) && isShown.matches(it)
                }
                found == displayed
            }
            if (met) return
            throw PerformException.Builder()
                .withActionDescription(description)
                .withViewDescription(HumanReadables.describe(view))
                .withCause(TimeoutException(description))
                .build()
        }
    }
}
