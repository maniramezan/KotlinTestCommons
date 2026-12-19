package io.github.maniramezan.testcommons.device

import android.os.SystemClock
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@RunWith(AndroidJUnit4::class)
class GesturesDeviceTest {
    private val fixture = FixtureRule()

    @get:Rule
    val rules: RuleChain = withDiagnostics(fixture)

    private val device get() = fixture.device

    @Test
    fun keyboardVisibilityFollowsFieldFocus() {
        assertFalse(device.isKeyboardVisible())
        fixture.scenario.onActivity { activity ->
            val field = activity.findViewById<EditText>(android.R.id.edit)
            field.requestFocus()
            activity.getSystemService(InputMethodManager::class.java).showSoftInput(field, 0)
        }
        assertTrue(waitForKeyboard(visible = true), "keyboard never appeared")
        device.pressBackReliably()
        assertTrue(waitForKeyboard(visible = false), "keyboard never hid")
    }

    private fun waitForKeyboard(visible: Boolean): Boolean {
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (device.isKeyboardVisible() != visible && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(100)
        }
        return device.isKeyboardVisible() == visible
    }

    @Test
    fun gesturesAndBackNavigation() {
        val save = device.uniqueObject(By.text("Save")).visibleBounds
        assertTrue(
            device.dragWithHold(
                fromX = save.centerX(),
                fromY = save.centerY(),
                toX = save.centerX(),
                toY = save.centerY() + 50,
                duration = 100.milliseconds,
                hold = Duration.ZERO,
            ),
        )
        assertTrue(device.pressBackReliably())
    }

    @Test
    fun theDefaultHoldOutlastsTheLongPress() {
        val save = device.uniqueObject(By.text("Save")).visibleBounds
        assertTrue(device.dragWithHold(save.centerX(), save.centerY(), save.centerX() + 4, save.centerY()))
        assertTrue(device.wait(Until.hasObject(By.text("Held")), 5_000))
    }

    @Test
    fun negativeDragDurationsAreRejected() {
        assertFailsWith<IllegalArgumentException> {
            device.dragWithHold(0, 0, 10, 10, settle = (-1).milliseconds)
        }
    }
}
