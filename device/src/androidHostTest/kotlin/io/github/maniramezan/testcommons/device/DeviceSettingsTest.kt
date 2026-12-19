package io.github.maniramezan.testcommons.device

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DeviceSettingsTest {
    /** A device whose settings live in a map; `null` values are unset. */
    private class FakeShell(
        val settings: MutableMap<String, String?> = mutableMapOf(),
        var night: String = "no",
        val failOn: Set<String> = emptySet(),
    ) : ShellRunner {
        val commands = mutableListOf<String>()

        override fun run(command: String): String {
            commands += command
            if (command in failOn) throw IllegalStateException("failed: $command")
            val parts = command.split(" ")
            return when {
                command == "cmd uimode night" -> "Night mode: $night\n"

                command.startsWith("cmd uimode night ") -> {
                    night = parts[3]
                    ""
                }

                parts[1] == "get" -> "${settings["${parts[2]} ${parts[3]}"]}\n"

                parts[1] == "put" -> {
                    settings["${parts[2]} ${parts[3]}"] = parts[4]
                    ""
                }

                parts[1] == "delete" -> {
                    settings.remove("${parts[2]} ${parts[3]}")
                    ""
                }

                else -> error("unexpected command: $command")
            }
        }
    }

    private val initial = mapOf(
        "global window_animation_scale" to "1.0",
        "global transition_animation_scale" to "0.5",
        "system font_scale" to "1.0",
        "system accelerometer_rotation" to "1",
        "system user_rotation" to "0",
    )

    private fun requested(
        animations: Boolean? = null,
        darkMode: Boolean? = null,
        fontScale: Float? = null,
        landscape: Boolean? = null,
    ) = RequestedDeviceSettings(animations, darkMode, fontScale, landscape)

    @Test
    fun appLocaleCommandsAreValidated() {
        assertEquals(
            "cmd locale set-app-locales com.example.app --locales fa-IR,en",
            appLocalesCommand("com.example.app", listOf("fa-IR", "en")),
        )
        assertEquals("cmd locale set-app-locales com.example --locales ", appLocalesCommand("com.example", emptyList()))
        assertFailsWith<IllegalArgumentException> { appLocalesCommand("com.example; reboot", listOf("en")) }
        assertFailsWith<IllegalArgumentException> { appLocalesCommand("example", listOf("en")) }
        assertFailsWith<IllegalArgumentException> { appLocalesCommand("com.example", listOf("en;rm")) }
    }

    @Test
    fun restoringWritesBackEveryReplacedValueAndDeletesUnsetOnes() {
        val shell = FakeShell(initial.toMutableMap(), night = "auto")
        var rotatedTo: Boolean? = null
        val restore = applyDeviceSettings(
            requested(animations = false, darkMode = true, fontScale = 1.3f, landscape = true),
            shell,
        ) { landscape ->
            rotatedTo = landscape
            shell.settings["system accelerometer_rotation"] = "0"
            shell.settings["system user_rotation"] = "1"
        }
        assertEquals("0", shell.settings["global window_animation_scale"])
        assertEquals("0", shell.settings["global transition_animation_scale"])
        assertEquals("0", shell.settings["global animator_duration_scale"])
        assertEquals("1.3", shell.settings["system font_scale"])
        assertEquals("yes", shell.night)
        assertEquals(true, rotatedTo)

        restoreDeviceSettings(restore, shell, failure = null)
        assertEquals<Map<String, String?>>(initial, shell.settings)
        assertEquals("auto", shell.night)
        assertTrue("settings delete global animator_duration_scale" in shell.commands)
    }

    @Test
    fun restoringRunsInTheReverseOrderOfApplying() {
        val shell = FakeShell(initial.toMutableMap())
        val restore = applyDeviceSettings(requested(animations = true, landscape = false), shell) {}
        assertEquals(
            listOf(
                "settings put system user_rotation 0",
                "settings put system accelerometer_rotation 1",
                "settings delete global animator_duration_scale",
                "settings put global transition_animation_scale 0.5",
                "settings put global window_animation_scale 1.0",
            ),
            restore,
        )
        assertEquals("1", shell.settings["global animator_duration_scale"])
    }

    @Test
    fun nullSettingsAreLeftAlone() {
        val shell = FakeShell(initial.toMutableMap())
        val restore = applyDeviceSettings(requested(), shell) { error("unexpected rotation") }
        assertEquals(emptyList<String>(), restore)
        assertEquals(emptyList<String>(), shell.commands)
    }

    @Test
    fun aFailedStepRestoresTheStepsAlreadyTaken() {
        val shell = FakeShell(initial.toMutableMap())
        val failure = IllegalStateException("rotation failed")
        val thrown = assertFailsWith<IllegalStateException> {
            applyDeviceSettings(requested(fontScale = 2f, landscape = true), shell) { throw failure }
        }
        assertSame(failure, thrown)
        assertEquals<Map<String, String?>>(initial, shell.settings)
    }

    @Test
    fun everyRestoreCommandRunsEvenAfterOneFails() {
        val shell = FakeShell(failOn = setOf("first", "second"))
        val thrown = assertFailsWith<IllegalStateException> {
            restoreDeviceSettings(
                listOf("first", "second", "settings put system font_scale 1.0"),
                shell,
                failure = null,
            )
        }
        assertEquals("1.0", shell.settings["system font_scale"])
        assertEquals("failed: first", thrown.cause?.message)
        assertEquals("failed: second", thrown.cause?.suppressed?.single()?.message)
    }

    @Test
    fun restoreFailuresAreAddedToTheTestsOwnFailure() {
        val shell = FakeShell(failOn = setOf("first"))
        val failure = AssertionError("test failed")
        restoreDeviceSettings(listOf("first", "settings put system font_scale 1.0"), shell, failure)
        assertEquals("failed: first", failure.suppressed.single().message)
        assertEquals("1.0", shell.settings["system font_scale"])
    }

    @Test
    fun unexpectedCurrentValuesAreRejected() {
        assertEquals("settings delete system font_scale", restoreSettingCommand("system", "font_scale", "null\n"))
        assertEquals("settings delete system font_scale", restoreSettingCommand("system", "font_scale", ""))
        assertEquals("settings put system font_scale 1.15", restoreSettingCommand("system", "font_scale", "1.15"))
        assertEquals("settings put system user_rotation -1", restoreSettingCommand("system", "user_rotation", "-1"))
        assertFailsWith<IllegalStateException> { restoreSettingCommand("system", "font_scale", "1; reboot") }
        assertEquals("yes", nightMode("Night mode: yes\n"))
        assertEquals("custom_bedtime", nightMode("Night mode: custom_bedtime"))
        assertFailsWith<IllegalStateException> { nightMode("Unknown command: night") }
        assertFailsWith<IllegalStateException> { nightMode("Night mode: yes; reboot") }
    }

    @Test
    fun fontScalesMustBePositiveAndFinite() {
        for (scale in listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY)) {
            assertFailsWith<IllegalArgumentException> { requested(fontScale = scale) }
        }
    }
}
