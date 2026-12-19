package io.github.maniramezan.testcommons.device

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry

/**
 * Launches the instrumented app's launcher activity in a fresh task.
 *
 * Use it in a test that instruments the app under test, and close the scenario when done. To start
 * an app the test does not instrument, use UiAutomator's `uiAutomator { startApp(packageName) }`.
 *
 * ```kotlin
 * launchTargetApp { putExtra("onboarding", false) }.use { scenario -> ... }
 * ```
 *
 * @param configure Adjusts the launch intent, for example to add extras. Keep its action,
 *   categories, and component, which identify the launched activity.
 * @return The scenario for the launched activity.
 * @throws IllegalStateException when the app has no launcher activity.
 */
public fun launchTargetApp(configure: Intent.() -> Unit = {}): ActivityScenario<Activity> {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    return ActivityScenario.launch(targetLaunchIntent(context).apply(configure))
}

/**
 * Opens [uri] in the instrumented app in a fresh task, as a link from another app would.
 *
 * The intent is an `ACTION_VIEW` of [uri] limited to the app under test, so the app's own intent
 * filters choose the activity. Add `Intent.CATEGORY_BROWSABLE` in [configure] to require a filter
 * that accepts links from a browser.
 *
 * @param uri The link to open, such as `https://example.com/items/42` or `example://items/42`.
 * @param configure Adjusts the intent before it is sent. Keep its action and data, which identify
 *   the launched activity.
 * @return The scenario for the activity that handled the link.
 * @throws IllegalStateException when no activity of the app handles [uri].
 */
public fun launchDeepLink(uri: Uri, configure: Intent.() -> Unit = {}): ActivityScenario<Activity> {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val intent = deepLinkIntent(uri, context.packageName).apply(configure)
    checkNotNull(intent.resolveActivity(context.packageManager)) {
        "No activity of ${context.packageName} handles $uri"
    }
    return ActivityScenario.launch(intent)
}

/** Returns the launcher intent of [context]'s app, starting a fresh task. */
internal fun targetLaunchIntent(context: Context): Intent {
    val intent = checkNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName)) {
        "No launcher activity found for ${context.packageName}"
    }
    return intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
}

/** Returns an intent that views [uri] in [packageName], starting a fresh task. */
internal fun deepLinkIntent(uri: Uri, packageName: String): Intent =
    Intent(Intent.ACTION_VIEW, uri)
        .setPackage(packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
