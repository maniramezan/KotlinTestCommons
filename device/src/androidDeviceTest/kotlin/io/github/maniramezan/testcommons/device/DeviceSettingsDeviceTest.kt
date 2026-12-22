package io.github.maniramezan.testcommons.device

import android.os.Build
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class DeviceSettingsDeviceTest {
    @get:Rule
    val fixture = FixtureRule()

    private val device get() = fixture.device

    private fun setting(namespace: String, key: String): String =
        device.executeShellCommand("settings get $namespace $key").trim()

    private fun animationScales(): List<String> =
        listOf("window_animation_scale", "transition_animation_scale", "animator_duration_scale")
            .map { setting("global", it) }

    private fun nightMode(): String = device.executeShellCommand("cmd uimode night").trim()

    @Test
    fun restoresTheSystemLocaleWithAnEmptyList() {
        assumeTrue(Build.VERSION.SDK_INT >= 33)
        val pkg = InstrumentationRegistry.getInstrumentation().targetContext.packageName
        try {
            device.setAppLocales(pkg, listOf("fr-FR"))
            assertTrue(device.executeShellCommand("cmd locale get-app-locales $pkg").contains("fr-FR"))
        } finally {
            device.setAppLocales(pkg, emptyList())
        }
        assertFalse(device.executeShellCommand("cmd locale get-app-locales $pkg").contains("fr-FR"))
    }

    @Test
    fun theRuleTurnsAnimationsOffAndRestoresThePreviousScales() {
        val before = animationScales()
        var during = emptyList<String>()
        val statement = object : Statement() {
            override fun evaluate() {
                during = animationScales()
            }
        }
        DeviceSettingsRule().apply(statement, Description.EMPTY).evaluate()
        assertEquals(listOf("0", "0", "0"), during)
        assertEquals(before, animationScales())
    }

    @Test
    fun fontScaleAndDarkModeAreRestoredEvenWhenTheBlockFails() {
        val fontScale = setting("system", "font_scale")
        val night = nightMode()
        val dark = night != "Night mode: yes"
        val expected = IllegalStateException("block failed")
        val result = runCatching {
            device.withDeviceSettings(fontScale = 1.3f, darkMode = dark) {
                assertEquals("1.3", setting("system", "font_scale"))
                assertEquals(if (dark) "Night mode: yes" else "Night mode: no", nightMode())
                throw expected
            }
        }
        assertSame(expected, result.exceptionOrNull())
        val restored = setting("system", "font_scale")
        if (fontScale == "null" && restored != "null") {
            assertEquals(1f, restored.toFloat())
        } else {
            assertEquals(fontScale, restored)
        }
        assertEquals(night, nightMode())
    }

    // Temporary: repeated to catch the intermittent failure with diagnostics.
    @Test
    fun landscapeIsRestoredToThePreviousRotationSettings() = repeat(40) { restoreLandscapeOnce() }

    private fun restoreLandscapeOnce() {
        val accelerometer = setting("system", "accelerometer_rotation")
        val userRotation = setting("system", "user_rotation")
        val rotation = device.displayRotation
        val inLandscape = device.withDeviceSettings(landscape = true) {
            device.displayWidth > device.displayHeight
        }
        assertTrue(inLandscape)
        val deadline = SystemClock.uptimeMillis() + 5_000
        fun restored(): Boolean =
            device.displayRotation == rotation &&
                setting("system", "accelerometer_rotation") == accelerometer &&
                setting("system", "user_rotation") == userRotation
        while (!restored() && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(100)
        }
        assertEquals(accelerometer, setting("system", "accelerometer_rotation"))
        assertEquals(userRotation, setting("system", "user_rotation"))
        assertEquals(rotation, device.displayRotation)
    }
}
