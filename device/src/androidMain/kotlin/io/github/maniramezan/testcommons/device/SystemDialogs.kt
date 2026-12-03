package io.github.maniramezan.testcommons.device

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How long a dialog gets to close after its button is pressed. */
private val DialogCloseTimeout: Duration = 2.seconds

/** How many times Wait is pressed on a dialog that stays up. */
private const val MAX_PRESSES = 2

/** Parts of a package id too common to identify an app in a dialog's title. */
private val genericPackageParts = setOf(
    "com", "org", "net", "android", "app", "apps", "ios", "qa", "debug", "dev", "staging",
)

/**
 * Presses Wait on another app's "isn't responding" dialog when one covers the screen.
 *
 * That dialog takes window focus from the app under test, so Espresso calls fail with
 * `RootViewWithoutFocusException` until it is answered. Compose semantics queries and actions are
 * not affected.
 *
 * Only Wait is pressed, never Close app. A crash dialog has no Wait and is left alone. So is the
 * dialog of [appPackage] itself, recognized by a distinctive part of the package id in its title,
 * because that hang belongs to the app under test.
 *
 * @param appPackage The package of the app under test.
 * @param timeout The nonnegative time the dialog gets to close after each press.
 * @return Whether a dialog was answered and has closed.
 * @throws IllegalArgumentException when [timeout] is negative.
 */
public fun UiDevice.answerSystemDialog(appPackage: String, timeout: Duration = DialogCloseTimeout): Boolean {
    val closeMillis = waitMillis(timeout)
    repeat(MAX_PRESSES) { press ->
        val wait = findObject(By.res("android", "aerr_wait")) ?: return press > 0
        val title = findObject(By.res("android", "alertTitle"))?.text ?: return false
        if (dialogTitleNamesPackage(title, appPackage)) return false
        wait.click()
        if (wait(Until.gone(By.res("android", "aerr_wait")), closeMillis) == true) return true
    }
    return false
}

/**
 * Runs [step], and runs it once more if it failed while another app's "isn't responding" dialog
 * covered the screen and [answerSystemDialog] answered it.
 *
 * A failure with no such dialog on screen is rethrown unchanged. Wrap waits, and Espresso calls that
 * fail for want of window focus: Espresso waits for focus before it sends any event, so the first
 * attempt sent nothing. Espresso gives up on focus after about 10 seconds, which is what a covered
 * step costs before it is answered.
 *
 * @param appPackage The package of the app under test; the instrumentation's target by default.
 * @param step The step to run.
 * @return What [step] returned.
 * @throws Throwable The first failure when no dialog was answered, otherwise the retry's failure.
 */
public fun <T> answeringSystemDialog(
    appPackage: String = InstrumentationRegistry.getInstrumentation().targetContext.packageName,
    step: () -> T,
): T = retryingAfterAnswer(
    answer = { UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).answerSystemDialog(appPackage) },
    step = step,
)

internal fun <T> retryingAfterAnswer(answer: () -> Boolean, step: () -> T): T =
    try {
        step()
    } catch (
        @Suppress("TooGenericExceptionCaught")
        failure: Throwable,
    ) {
        if (failure is VirtualMachineError || !answer()) throw failure
        step()
    }

/**
 * Whether [title] names the app [packageName], judged by a distinctive part of the package id
 * ("Exampleapp isn't responding" for `com.exampleapp.android.qa`).
 */
internal fun dialogTitleNamesPackage(title: String, packageName: String): Boolean {
    val lowered = title.lowercase()
    return packageName.lowercase().split('.')
        .any { it.length > 3 && it !in genericPackageParts && lowered.contains(it) }
}
