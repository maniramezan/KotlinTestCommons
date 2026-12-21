package io.github.maniramezan.testcommons.device

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.watcher.ScopedUiWatcher

/**
 * Recognizes another app's "isn't responding" (ANR) dialog for UiAutomator's `watchFor`.
 *
 * UiAutomator runs registered watchers while a query is still looking for its element, so a dialog
 * that covers the screen is answered and the query goes on. The dialog of [appPackage] itself is
 * never reported, because that hang belongs to the app under test; see [dismissAnrDialog]. Espresso
 * steps do not run watchers: wrap them in [retryingAfterAnrDialog].
 *
 * ```kotlin
 * @Test fun search() = uiAutomator {
 *     watchFor(AnrDialogWatcher()) { clickWait() }
 *     onElement { textAsString() == "Search" }.click()
 * }
 * ```
 *
 * @param appPackage The package of the app under test; the instrumentation's target by default.
 */
public class AnrDialogWatcher(private val appPackage: String = targetPackageName()) :
    ScopedUiWatcher<AnrDialogWatcher.Scope> {
    private val label: String? by lazy(LazyThreadSafetyMode.NONE) { appLabel(appPackage) }

    /**
     * Returns whether another app's "isn't responding" dialog is on screen.
     *
     * @return `true` when a dialog that does not name [appPackage] shows a Wait button.
     */
    override fun isVisible(): Boolean = device().otherAppAnrWaitButton(appPackage) { label } != null

    /**
     * Returns the actions available on the dialog.
     *
     * @return The scope whose actions answer the dialog.
     */
    override fun scope(): Scope = Scope()

    /** The actions available on a visible dialog. */
    public inner class Scope internal constructor() {
        /**
         * Presses Wait, never Close app, when another app's dialog is still on screen.
         *
         * @return `true` when Wait was pressed; `false` when the dialog had already closed.
         */
        public fun clickWait(): Boolean =
            device().otherAppAnrWaitButton(appPackage) { label }?.clickIfPresent() ?: false
    }

    private fun device(): UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
}
