package io.github.maniramezan.testcommons.device

import android.os.Build
import android.os.SystemClock
import androidx.test.uiautomator.UiDevice

/** A valid application package name, safe to pass to a shell command. */
internal val PACKAGE_NAME = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")
private val LANGUAGE_TAG = Regex("^[A-Za-z]{2,8}(-[A-Za-z0-9]{1,8})*$")
private val ANIMATION_SCALES = listOf("window_animation_scale", "transition_animation_scale", "animator_duration_scale")
private val NUMERIC_SETTING = Regex("^-?[0-9]+(\\.[0-9]+)?$")
private val NIGHT_MODE = Regex("^Night mode: ([a-z_]+)$", RegexOption.MULTILINE)

// The system UI reacts to a new rotation lock in the background, a few hundred milliseconds late on a
// loaded emulator. Unlocking before it has done so makes it lock the rotation again. It gives no
// signal when it is done, so the lock is held for a fixed time.
private const val ROTATION_LOCK_HOLD_MILLIS = 1_000L

/**
 * Sets the per-app languages of [packageName], like choosing an app language in Settings.
 *
 * The XCUITest counterpart passes `-AppleLanguages` at launch; on Android 13+ the system stores
 * per-app locales instead. Relaunch the app afterward. The setting outlives the test and the app's
 * process, so restore it in a `finally` block or an `@After` method: an empty list restores the
 * system locale.
 *
 * @param packageName The app whose locales to set.
 * @param languageTags BCP 47 tags in preference order, such as `listOf("fa-IR")`.
 * @throws IllegalArgumentException for an invalid package name or language tag.
 * @throws UnsupportedOperationException below Android 13.
 */
public fun UiDevice.setAppLocales(packageName: String, languageTags: List<String>) {
    val command = appLocalesCommand(packageName, languageTags)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        throw UnsupportedOperationException("Per-app locales need Android 13 (API 33) or later")
    }
    executeShellCommand(command)
}

/**
 * Changes device settings, runs [block], and restores every value the change replaced, even when
 * [block] fails. A `null` argument leaves that setting alone.
 *
 * Settings unset before the change are deleted again rather than written with a default. The
 * settings are global to the device and outlive the test process, so a process that dies inside
 * [block] leaves them changed. [DeviceSettingsRule] applies the same settings around each test.
 *
 * - [animations] writes the window, transition, and animator duration scales: `0` turns them off,
 *   `1` runs them at normal speed.
 * - [darkMode] switches the system night mode with `cmd uimode night`, which recreates activities
 *   that do not handle the configuration change.
 * - [fontScale] writes the system font scale, as the display size and text settings do.
 * - [landscape] rotates to landscape or portrait and freezes rotation; restoring writes back the
 *   previous auto-rotate and user rotation settings.
 *
 * @param animations Whether animations run, or `null` to leave them.
 * @param darkMode Whether the system uses its dark theme, or `null` to leave it.
 * @param fontScale The positive font scale, such as `1.3f`, or `null` to leave it.
 * @param landscape Whether the display is in landscape, or `null` to leave rotation.
 * @param block The code to run with the settings applied.
 * @return What [block] returned.
 * @throws IllegalArgumentException when [fontScale] is not a positive finite number.
 * @throws IllegalStateException when the device reports a current value that cannot be restored, or
 *   a restore command fails after [block] succeeded.
 */
public fun <T> UiDevice.withDeviceSettings(
    animations: Boolean? = null,
    darkMode: Boolean? = null,
    fontScale: Float? = null,
    landscape: Boolean? = null,
    block: () -> T,
): T {
    val restore = applyDeviceSettings(RequestedDeviceSettings(animations, darkMode, fontScale, landscape))
    var failure: Throwable? = null
    try {
        return block()
    } catch (blockFailure: Throwable) {
        failure = blockFailure
        throw blockFailure
    } finally {
        restoreDeviceSettings(restore, failure)
    }
}

/** Runs a shell command on the device and returns its output. */
internal fun interface ShellRunner {
    fun run(command: String): String
}

/** The device settings a test asks for; `null` leaves a setting alone. */
internal class RequestedDeviceSettings(
    val animations: Boolean?,
    val darkMode: Boolean?,
    val fontScale: Float?,
    val landscape: Boolean?,
) {
    init {
        if (fontScale != null) {
            require(fontScale.isFinite() && fontScale > 0f) { "fontScale must be a positive finite number: $fontScale" }
        }
    }
}

private fun UiDevice.settingsRunner(): ShellRunner = ShellRunner { command ->
    if (command.startsWith("settings put system user_rotation ") || command == "settings delete system user_rotation") {
        try {
            unfreezeRotation()
        } finally {
            executeShellCommand(command)
        }
        ""
    } else {
        executeShellCommand(command)
    }
}

/** Applies [requested] on this device and returns the commands that restore what it replaced. */
internal fun UiDevice.applyDeviceSettings(requested: RequestedDeviceSettings): List<String> =
    applyDeviceSettings(requested, settingsRunner()) { landscape ->
        if (landscape) setOrientationLandscape() else setOrientationPortrait()
        waitForIdle()
        SystemClock.sleep(ROTATION_LOCK_HOLD_MILLIS)
    }

/**
 * Runs the [commands] from [applyDeviceSettings] on this device and waits for it to settle. A
 * restore failure is added to [failure] when there is one, and thrown otherwise.
 */
internal fun UiDevice.restoreDeviceSettings(commands: List<String>, failure: Throwable?) {
    restoreDeviceSettings(commands, settingsRunner(), failure)
    waitForIdle()
}

/**
 * Applies [requested] through [shell], rotating with [rotate], and returns the commands that
 * restore the values it replaced, in the order to run them. Each value is recorded before it is
 * replaced; when a step fails, the steps already taken are restored and the failure is rethrown.
 */
internal fun applyDeviceSettings(
    requested: RequestedDeviceSettings,
    shell: ShellRunner,
    rotate: (landscape: Boolean) -> Unit,
): List<String> {
    val undo = ArrayList<String>()
    try {
        requested.animations?.let { enabled ->
            val scale = if (enabled) "1" else "0"
            for (key in ANIMATION_SCALES) replaceSetting(shell, "global", key, scale, undo)
        }
        requested.fontScale?.let { replaceSetting(shell, "system", "font_scale", it.toString(), undo) }
        requested.darkMode?.let { dark ->
            undo += "cmd uimode night ${nightMode(shell.run("cmd uimode night"))}"
            shell.run("cmd uimode night ${if (dark) "yes" else "no"}")
        }
        requested.landscape?.let { landscape ->
            undo += restoreSettingCommand("system", "accelerometer_rotation", shell)
            undo += restoreSettingCommand("system", "user_rotation", shell)
            rotate(landscape)
        }
    } catch (failure: Throwable) {
        restoreDeviceSettings(undo.asReversed(), shell, failure)
        throw failure
    }
    return undo.asReversed().toList()
}

/**
 * Runs every command in [commands], even after one fails. Failures are added to [failure] when
 * there is one; otherwise an [IllegalStateException] is thrown, caused by the first failure, with
 * the rest suppressed in that cause.
 */
@Suppress("TooGenericExceptionCaught")
internal fun restoreDeviceSettings(commands: List<String>, shell: ShellRunner, failure: Throwable?) {
    var restoreFailure: Throwable? = null
    for (command in commands) {
        try {
            shell.run(command)
        } catch (commandFailure: Exception) {
            val primary = failure ?: restoreFailure
            if (primary == null) restoreFailure = commandFailure else primary.addSuppressed(commandFailure)
        }
    }
    restoreFailure?.let { throw IllegalStateException("Could not restore device settings", it) }
}

internal fun appLocalesCommand(packageName: String, languageTags: List<String>): String {
    require(PACKAGE_NAME.matches(packageName)) { "Invalid package name: $packageName" }
    languageTags.forEach { require(LANGUAGE_TAG.matches(it)) { "Invalid language tag: $it" } }
    return "cmd locale set-app-locales $packageName --locales ${languageTags.joinToString(",")}"
}

/** Returns the night mode named in `cmd uimode night` [output], such as `yes`, `no`, or `auto`. */
internal fun nightMode(output: String): String =
    NIGHT_MODE.find(output)?.groupValues?.get(1)
        ?: throw IllegalStateException("Unexpected night mode output: ${output.trim()}")

/**
 * Returns the command that writes back the value of setting [key] in [namespace] that `settings get`
 * printed as [current], deleting a setting that was unset.
 */
internal fun restoreSettingCommand(namespace: String, key: String, current: String): String {
    val value = current.trim()
    return when {
        value.isEmpty() || value == "null" -> "settings delete $namespace $key"
        NUMERIC_SETTING.matches(value) -> "settings put $namespace $key $value"
        else -> throw IllegalStateException("Unexpected value of $namespace $key: $value")
    }
}

private fun restoreSettingCommand(namespace: String, key: String, shell: ShellRunner): String =
    restoreSettingCommand(namespace, key, shell.run("settings get $namespace $key"))

private fun replaceSetting(
    shell: ShellRunner,
    namespace: String,
    key: String,
    value: String,
    undo: MutableList<String>,
) {
    undo += restoreSettingCommand(namespace, key, shell)
    shell.run("settings put $namespace $key $value")
}
