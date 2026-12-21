package io.github.maniramezan.testcommons.device

import org.junit.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PermissionsTest {
    private val camera = "android.permission.CAMERA"
    private val location = "android.permission.ACCESS_FINE_LOCATION"
    private val controller = "com.android.permissioncontroller:id"

    @Test
    fun commandsGrantOrRevokeOnePermissionOfAPackage() {
        assertEquals("pm grant com.example.app $camera", permissionCommand(true, "com.example.app", camera))
        assertEquals("pm revoke com.example.app $camera", permissionCommand(false, "com.example.app", camera))
        assertEquals(
            "pm grant com.example.app com.example.app.permission.READ_ITEMS",
            permissionCommand(true, "com.example.app", "com.example.app.permission.READ_ITEMS"),
        )
    }

    @Test
    fun namesThatCouldAddToTheCommandAreRejected() {
        assertFailsWith<IllegalArgumentException> { permissionCommand(true, "com.example.app; reboot", camera) }
        assertFailsWith<IllegalArgumentException> { permissionCommand(true, "example", camera) }
        assertFailsWith<IllegalArgumentException> { permissionCommand(true, "com.example.app", "$camera; reboot") }
        assertFailsWith<IllegalArgumentException> { permissionCommand(true, "com.example.app", "$camera $location") }
        assertFailsWith<IllegalArgumentException> { permissionCommand(false, "com.example.app", "CAMERA") }
        assertFailsWith<IllegalArgumentException> { permissionCommand(false, "com.example.app", "") }
    }

    @Test
    fun eachPermissionIsChangedInOrderWithItsCommand() {
        val changes = mutableListOf<Pair<String, String>>()
        changePermissions(true, listOf(camera, location), "com.example.app") { permission, command ->
            changes += permission to command
        }
        assertEquals(
            listOf(
                camera to "pm grant com.example.app $camera",
                location to "pm grant com.example.app $location",
            ),
            changes,
        )
    }

    @Test
    fun nothingIsChangedWhenANameIsInvalid() {
        var changes = 0
        assertFailsWith<IllegalArgumentException> {
            changePermissions(false, listOf(camera, "not a permission"), "com.example.app") { _, _ -> changes++ }
        }
        assertFailsWith<IllegalArgumentException> {
            changePermissions(true, listOf(camera), "com.example.app; reboot") { _, _ -> changes++ }
        }
        changePermissions(true, emptyList(), "com.example.app") { _, _ -> changes++ }
        assertEquals(0, changes)
    }

    @Test
    fun aShellChangeThatTakesEffectSucceeds() {
        val commands = mutableListOf<String>()
        val shell = { command: String ->
            commands += command
            "\n"
        }
        changePermissionWithShell(true, "pm grant com.example.app $camera", shell) { true }
        changePermissionWithShell(false, "pm revoke com.example.app $camera", shell) { false }
        assertEquals(listOf("pm grant com.example.app $camera", "pm revoke com.example.app $camera"), commands)
    }

    @Test
    fun aShellChangeThatPrintsOutputFailsWithoutCheckingThePermission() {
        var checks = 0
        val failure = assertFailsWith<SecurityException> {
            changePermissionWithShell(true, "pm grant com.example.app $camera", { " Unknown package\n" }) {
                checks++
                true
            }
        }
        assertEquals("pm grant com.example.app $camera failed: Unknown package", failure.message)
        assertEquals(0, checks)
    }

    @Test
    fun aSilentShellChangeThatLeavesThePermissionUnchangedFails() {
        val notGranted = assertFailsWith<SecurityException> {
            changePermissionWithShell(true, "pm grant com.example.app $camera", { "" }) { false }
        }
        assertContains(notGranted.message.orEmpty(), "left the permission denied")
        val notRevoked = assertFailsWith<SecurityException> {
            changePermissionWithShell(false, "pm revoke com.example.app $camera", { "" }) { true }
        }
        assertContains(notRevoked.message.orEmpty(), "left the permission granted")
    }

    @Test
    fun allowingPrefersTheBroadestGrantShown() {
        val locationDialog = listOf(
            "$controller/permission_allow_one_time_button",
            "$controller/permission_allow_foreground_only_button",
        )
        assertEquals(1, choosePermissionButton(locationDialog, allow = true))
        val notificationDialog = listOf("$controller/permission_allow_button")
        assertEquals(0, choosePermissionButton(notificationDialog, allow = true))
        val photoDialog = listOf(
            "$controller/permission_allow_one_time_button",
            "$controller/permission_allow_all_button",
        )
        assertEquals(1, choosePermissionButton(photoDialog, allow = true))
        assertEquals(0, choosePermissionButton(listOf("$controller/permission_allow_one_time_button"), allow = true))
    }

    @Test
    fun denyingPrefersTheAnswerThatCanBeAskedAgain() {
        val names = listOf(
            "$controller/permission_deny_and_dont_ask_again_button",
            "com.android.packageinstaller:id/permission_deny_button",
        )
        assertEquals(1, choosePermissionButton(names, allow = false))
        assertEquals(0, choosePermissionButton(names.take(1), allow = false))
    }

    @Test
    fun noButtonIsChosenWhenNoneGivesTheAnswer() {
        val names = listOf("$controller/permission_deny_button", "", "$controller/permission_message")
        assertNull(choosePermissionButton(names, allow = true))
        assertNull(choosePermissionButton(listOf("$controller/permission_allow_button"), allow = false))
        assertNull(choosePermissionButton(emptyList(), allow = false))
    }

    @Test
    fun buttonsAreRecognizedInEveryPermissionDialogPackage() {
        val allow = permissionButtonPattern(allow = true)
        val packages = listOf(
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
        )
        val buttons = listOf(
            "permission_allow_button",
            "permission_allow_all_button",
            "permission_allow_foreground_only_button",
            "permission_allow_one_time_button",
        )
        for (packageName in packages) {
            for (button in buttons) {
                val name = "$packageName:id/$button"
                assertTrue(allow.matcher(name).matches(), name)
            }
        }
        val deny = permissionButtonPattern(allow = false)
        assertTrue(deny.matcher("$controller/permission_deny_button").matches())
        assertTrue(deny.matcher("$controller/permission_deny_and_dont_ask_again_button").matches())
    }

    @Test
    fun otherButtonsAndPackagesAreNotRecognized() {
        val allow = permissionButtonPattern(allow = true)
        assertFalse(allow.matcher("$controller/permission_deny_button").matches())
        assertFalse(allow.matcher("com.example.app:id/permission_allow_button").matches())
        assertFalse(allow.matcher("comXandroid.permissioncontroller:id/permission_allow_button").matches())
        assertFalse(allow.matcher("$controller/permission_allow_button_extra").matches())
        assertFalse(allow.matcher("permission_allow_button").matches())
        val deny = permissionButtonPattern(allow = false)
        assertFalse(deny.matcher("$controller/permission_allow_button").matches())
    }
}
