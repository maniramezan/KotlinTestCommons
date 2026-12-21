package io.github.maniramezan.testcommons.device

import android.content.pm.PackageManager
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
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

/** The simple name of Espresso's package-private failure when no window has focus. */
private const val FOCUS_LOSS_FAILURE = "RootViewWithoutFocusException"

/** How deep a cause chain is searched. */
private const val MAX_CAUSE_DEPTH = 16

/** The Wait button of the system's "isn't responding" dialog. */
private val anrWaitButton: BySelector get() = By.res("android", "aerr_wait")

/** The title of a system alert dialog. */
private val anrTitle: BySelector get() = By.res("android", "alertTitle")

/**
 * Presses Wait on another app's "isn't responding" (ANR) dialog when one covers the screen.
 *
 * That dialog takes window focus from the app under test, so Espresso calls fail with
 * `RootViewWithoutFocusException` until it is answered. Compose semantics queries and actions are
 * not affected.
 *
 * Only Wait is pressed, never Close app. A crash dialog has no Wait and is left alone. So is the
 * dialog of [appPackage] itself, recognized by its app label, its package id, or a distinctive part
 * of that id in the title, because that hang belongs to the app under test. Each dialog is judged by
 * the title of its own window. Looking for the dialog waits for the device to be idle first, as
 * every UiAutomator query does. A dialog that stays up after a press is pressed once more.
 *
 * @param appPackage The package of the app under test; the instrumentation's target by default.
 * @param timeout The nonnegative time the dialog gets to close after each press.
 * @return Whether another app's dialog was on screen and has closed.
 * @throws IllegalArgumentException when [timeout] is negative.
 */
public fun UiDevice.dismissAnrDialog(
    appPackage: String = targetPackageName(),
    timeout: Duration = DialogCloseTimeout,
): Boolean {
    val closeMillis = waitMillis(timeout)
    val label = lazy(LazyThreadSafetyMode.NONE) { appLabel(appPackage) }
    return answerAnrDialog(
        find = { otherAppAnrWaitButton(appPackage) { label.value } },
        press = { button -> button.clickIfPresent() },
        closed = { wait(Until.gone(anrWaitButton), closeMillis) == true },
    )
}

/**
 * Runs [step], and runs it once more if it failed because no window had focus while another app's
 * "isn't responding" dialog covered the screen, after [dismissAnrDialog] answered it.
 *
 * Only Espresso's `RootViewWithoutFocusException`, thrown or as a cause, leads to a retry. Espresso
 * waits for window focus before it sends any event, so that attempt sent nothing and running it
 * again cannot repeat an action. Any other failure is rethrown unchanged without looking for a
 * dialog. Espresso gives up on focus after about 10 seconds, which is what a covered step costs
 * before it is answered. For UiAutomator steps in a `uiAutomator { }` test, register
 * [AnrDialogWatcher] instead.
 *
 * The default [appPackage] suits a test that instruments the app it drives. A test module that
 * drives another app should pass that app's package, or the app's own dialog may be answered.
 *
 * @param appPackage The package of the app under test; the instrumentation's target by default.
 * @param step The step to run.
 * @return What [step] returned.
 * @throws Throwable The first failure when no dialog was answered; otherwise the retry's failure,
 *   with the first one suppressed in it.
 */
public fun <T> retryingAfterAnrDialog(
    appPackage: String = targetPackageName(),
    step: () -> T,
): T = retryingAfterAnswer(
    answer = { UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).dismissAnrDialog(appPackage) },
    step = step,
)

/** A Wait button of an "isn't responding" dialog on screen, with the [title] of the dialog it belongs to. */
internal class AnrDialog<B : Any>(val title: String?, val waitButton: B)

/**
 * Returns the Wait button of an "isn't responding" dialog on screen that belongs to an app other
 * than [appPackage]; `null` when there is none. [label] supplies the label of [appPackage] and is
 * read only when a dialog is on screen.
 */
internal fun UiDevice.otherAppAnrWaitButton(appPackage: String, label: () -> String?): UiObject2? =
    otherAppWaitButton(anrDialogs(), appPackage, label)

/**
 * Returns the Wait button of the first of [dialogs] that belongs to an app other than [appPackage],
 * whose label [label] supplies; `null` when every dialog has no title or a title that names the app.
 */
internal fun <B : Any> otherAppWaitButton(
    dialogs: List<AnrDialog<B>>,
    appPackage: String,
    label: () -> String?,
): B? =
    dialogs.firstOrNull { dialog ->
        val title = dialog.title
        title != null && !dialogTitleNamesApp(title, appPackage, label())
    }?.waitButton

/**
 * Presses the Wait button that [find] returns until [closed] reports the dialog gone, at most
 * [MAX_PRESSES] times.
 *
 * @return Whether a button was found and its dialog has closed.
 */
internal fun <B : Any> answerAnrDialog(find: () -> B?, press: (B) -> Unit, closed: () -> Boolean): Boolean {
    repeat(MAX_PRESSES) { presses ->
        val button = find() ?: return presses > 0
        press(button)
        if (closed()) return true
    }
    return false
}

/** Clicks this object, and returns whether it was still on screen to be clicked. */
internal fun UiObject2.clickIfPresent(): Boolean =
    try {
        click()
        true
    } catch (_: StaleObjectException) {
        false
    }

@Suppress("TooGenericExceptionCaught")
internal fun <T> retryingAfterAnswer(answer: () -> Boolean, step: () -> T): T {
    try {
        return step()
    } catch (failure: Throwable) {
        if (!failure.isWindowFocusLoss()) throw failure
        val answered = try {
            answer()
        } catch (lookFailure: Exception) {
            failure.addSuppressed(lookFailure)
            false
        }
        if (!answered) throw failure
        try {
            return step()
        } catch (retryFailure: Throwable) {
            // A step may rethrow the same instance, which cannot suppress itself.
            if (retryFailure !== failure) retryFailure.addSuppressed(failure)
            throw retryFailure
        }
    }
}

/** Whether this failure, or one of its causes, is Espresso finding no window with focus. */
internal fun Throwable.isWindowFocusLoss(): Boolean =
    generateSequence(this) { it.cause.takeIf { cause -> cause !== it } }
        .take(MAX_CAUSE_DEPTH)
        .any { it.javaClass.simpleName == FOCUS_LOSS_FAILURE }

/** The package of the instrumentation's target app. */
internal fun targetPackageName(): String = InstrumentationRegistry.getInstrumentation().targetContext.packageName

/** The label of [appPackage], or null when the package is not visible to the test. */
internal fun appLabel(appPackage: String): String? {
    val packageManager = InstrumentationRegistry.getInstrumentation().targetContext.packageManager
    return try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(appPackage, 0)).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}

/**
 * Whether [title] names the app: it contains the app's [label], its [packageName], which the system
 * shows for a process without a label, or a distinctive part of that id ("Exampleapp isn't
 * responding" for `com.exampleapp.android.qa`).
 */
internal fun dialogTitleNamesApp(title: String, packageName: String, label: String?): Boolean {
    val lowered = title.lowercase()
    if (!label.isNullOrBlank() && lowered.contains(label.lowercase())) return true
    val loweredPackage = packageName.lowercase()
    if (loweredPackage.isNotBlank() && lowered.contains(loweredPackage)) return true
    return loweredPackage.split('.')
        .any { it.length > 3 && it !in genericPackageParts && lowered.contains(it) }
}

/**
 * Every "isn't responding" dialog on screen: each Wait button with the title found in its own
 * window, so a title in another window, such as a dialog of the app under test, is never taken for
 * it. A button that leaves the screen while it is read is skipped.
 */
private fun UiDevice.anrDialogs(): List<AnrDialog<UiObject2>> =
    findObjects(anrWaitButton).mapNotNull { button ->
        try {
            val windowRoot = generateSequence(button) { it.parent }.last()
            AnrDialog(windowRoot.findObject(anrTitle)?.text, button)
        } catch (_: StaleObjectException) {
            null
        }
    }
