package io.github.maniramezan.testcommons.device

import android.view.accessibility.AccessibilityWindowInfo
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class GesturesTest {
    @Test
    fun dragPathEndsAtTheDestination() {
        assertEquals(1, moveSteps(0))
        assertEquals(50, moveSteps(500))
        assertEquals(listOf(5f to 10f, 10f to 20f), dragPath(0, 0, 10, 20, 2))
    }

    @Test
    fun theDefaultHoldOutlastsTheLongPressTimeout() {
        assertEquals(600.milliseconds, dragHold(400))
        assertEquals(1_500.milliseconds, dragHold(1_000))
        assertEquals(Duration.ZERO, dragHold(0))
    }

    @Test
    fun keyboardIsVisibleOnlyWithAnInputMethodWindow() {
        val application = AccessibilityWindowInfo.TYPE_APPLICATION
        assertTrue(hasInputMethodWindow(listOf(application, AccessibilityWindowInfo.TYPE_INPUT_METHOD)))
        assertFalse(hasInputMethodWindow(listOf(application)))
        assertFalse(hasInputMethodWindow(emptyList()))
    }
}
