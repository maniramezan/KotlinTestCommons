package io.github.maniramezan.testcommons.device

import android.app.UiAutomation
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import kotlin.time.Duration

private val PERMISSION_NAME = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")

/**
 * The resource packages of runtime permission dialogs: the permission controller since Android 10
 * and the package installer before it, under their AOSP and Google names.
 */
private const val PERMISSION_CONTROLLER = "com\\.(google\\.)?android\\.(permissioncontroller|packageinstaller)"

/**
 * The buttons that allow a permission, preferred in this order. A dialog shows "Allow", "Allow all",
 * or neither, never both.
 */
private val ALLOW_BUTTONS = listOf(
    "permission_allow_button",
    "permission_allow_all_button",
    "permission_allow_foreground_only_button",
    "permission_allow_one_time_button",
)

/** The buttons that deny a permission, preferred in this order. */
private val DENY_BUTTONS = listOf("permission_deny_button", "permission_deny_and_dont_ask_again_button")

/**
 * Grants runtime [permissions] to [packageName] without showing a dialog, as `adb shell pm grant` does.
 *
 * Unlike `GrantPermissionRule`, this works for any installed package and at any point in a test.
 * Every name is validated before the first permission is granted; a grant that fails leaves the
 * earlier ones in place.
 *
 * @param permissions Runtime permissions the package requests in its manifest, such as
 *   `android.permission.CAMERA`.
 * @param packageName The package to grant them to; the instrumentation's target by default.
 * @param uiAutomation The automation connection that grants them.
 * @throws IllegalArgumentException for an invalid package or permission name.
 * @throws SecurityException when a permission is not a runtime permission the package requests.
 */
public fun grantPermissions(
    vararg permissions: String,
    packageName: String = targetPackageName(),
    uiAutomation: UiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation,
) {
    changeRuntimePermissions(grant = true, permissions, packageName, uiAutomation)
}

/**
 * Revokes runtime [permissions] from [packageName], as `adb shell pm revoke` does.
 *
 * Revoking a granted permission kills the package's process, as revoking it in Settings does. When
 * the test runs in the app's own process, which is the case for a test that instruments the app it
 * drives, that ends the test run; revoke only from packages the test does not run in. Every name is
 * validated before the first permission is revoked.
 *
 * @param permissions Runtime permissions the package requests in its manifest.
 * @param packageName The package to revoke them from; the instrumentation's target by default.
 * @param uiAutomation The automation connection that revokes them.
 * @throws IllegalArgumentException for an invalid package or permission name.
 * @throws SecurityException when a permission is not a runtime permission the package requests.
 */
public fun revokePermissions(
    vararg permissions: String,
    packageName: String = targetPackageName(),
    uiAutomation: UiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation,
) {
    changeRuntimePermissions(grant = false, permissions, packageName, uiAutomation)
}

/**
 * Waits for a runtime permission dialog and presses its allow or deny button.
 *
 * Recognizes the dialog on AOSP and Google builds and before Android 10, where it belongs to a
 * different package; UiAutomator's `PermissionDialog` watcher only recognizes Google's. Allowing
 * prefers "Allow" or "Allow all", then "While using the app", then "Only this time". Denying prefers
 * "Don't allow", then "Don't allow and don't ask again". Several requests show one dialog each, so
 * answer each.
 *
 * @param allow Whether to allow the permission.
 * @param timeout The nonnegative wait budget for a dialog with such a button to appear.
 * @return `true` when a button was pressed; `false` when no dialog with such a button appeared in
 *   time, or it closed before the press.
 * @throws IllegalArgumentException when [timeout] is negative.
 */
public fun UiDevice.answerPermissionDialog(allow: Boolean, timeout: Duration = DefaultDeviceTimeout): Boolean {
    val selector = By.res(permissionButtonPattern(allow))
    val buttons = wait(Until.findObjects(selector), waitMillis(timeout)).orEmpty()
    val names = buttons.map { button -> runCatching { button.resourceName }.getOrNull().orEmpty() }
    val choice = choosePermissionButton(names, allow) ?: return false
    try {
        buttons[choice].click()
    } catch (_: StaleObjectException) {
        return false
    }
    waitForIdle()
    return true
}

/** Returns the pattern matching the full resource name of every button that allows or denies a permission. */
internal fun permissionButtonPattern(allow: Boolean): Pattern =
    Pattern.compile("^$PERMISSION_CONTROLLER:id/(${permissionButtons(allow).joinToString("|")})$")

/**
 * Returns the index of the button in [resourceNames] to press to allow or deny a permission, or
 * `null` when none of them does that.
 */
internal fun choosePermissionButton(resourceNames: List<String>, allow: Boolean): Int? {
    val entries = resourceNames.map { it.substringAfterLast('/') }
    return permissionButtons(allow)
        .firstNotNullOfOrNull { preferred -> entries.indexOf(preferred).takeIf { it >= 0 } }
}

/** Returns the `pm` command that grants or revokes [permission], validating both names. */
internal fun permissionCommand(grant: Boolean, packageName: String, permission: String): String {
    require(PACKAGE_NAME.matches(packageName)) { "Invalid package name: $packageName" }
    require(PERMISSION_NAME.matches(permission)) { "Invalid permission name: $permission" }
    return "pm ${if (grant) "grant" else "revoke"} $packageName $permission"
}

/**
 * Validates [packageName] and every one of [permissions], then passes each permission to [change]
 * with the `pm` command that grants or revokes it. Nothing is changed when a name is invalid.
 */
internal fun changePermissions(
    grant: Boolean,
    permissions: List<String>,
    packageName: String,
    change: (permission: String, command: String) -> Unit,
) {
    val commands = permissions.map { permissionCommand(grant, packageName, it) }
    permissions.zip(commands).forEach { (permission, command) -> change(permission, command) }
}

/**
 * Runs [command] through [shell] and verifies with [isGranted] that the permission ended up as asked.
 *
 * `pm` reports a failure on standard error, which the automation connection does not return, so an
 * empty output alone does not mean the command worked.
 *
 * @throws SecurityException when the command printed anything or left the permission unchanged.
 */
internal fun changePermissionWithShell(
    grant: Boolean,
    command: String,
    shell: (String) -> String,
    isGranted: () -> Boolean,
) {
    val output = shell(command).trim()
    if (output.isNotEmpty()) throw SecurityException("$command failed: $output")
    if (isGranted() != grant) {
        throw SecurityException("$command left the permission ${if (grant) "denied" else "granted"}")
    }
}

private fun permissionButtons(allow: Boolean): List<String> = if (allow) ALLOW_BUTTONS else DENY_BUTTONS

private fun changeRuntimePermissions(
    grant: Boolean,
    permissions: Array<out String>,
    packageName: String,
    uiAutomation: UiAutomation,
) {
    changePermissions(grant, permissions.asList(), packageName) { permission, command ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (grant) {
                uiAutomation.grantRuntimePermission(packageName, permission)
            } else {
                uiAutomation.revokeRuntimePermission(packageName, permission)
            }
            if (holdsPermission(packageName, permission) != grant) {
                throw SecurityException("$command did not set the requested permission state")
            }
        } else {
            changePermissionWithShell(grant, command, { uiAutomation.shellOutput(it) }) {
                holdsPermission(packageName, permission)
            }
        }
    }
}

private fun holdsPermission(packageName: String, permission: String): Boolean =
    InstrumentationRegistry.getInstrumentation().context.packageManager
        .checkPermission(permission, packageName) == PackageManager.PERMISSION_GRANTED

private fun UiAutomation.shellOutput(command: String): String =
    ParcelFileDescriptor.AutoCloseInputStream(executeShellCommand(command)).use {
        it.readBytes().decodeToString()
    }
