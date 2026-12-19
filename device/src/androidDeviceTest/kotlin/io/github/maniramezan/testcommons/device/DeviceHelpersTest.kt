package io.github.maniramezan.testcommons.device

import android.os.Build
import android.os.SystemClock
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@RunWith(AndroidJUnit4::class)
class DeviceHelpersTest {
    // AGP pulls the runner's additional test output directory before uninstalling the test APK, so
    // CI keeps the failure screenshot and hierarchy; the rule's default directory is removed with it.
    @get:Rule
    val diagnostics = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        ?.let { DiagnosticsOnFailureRule(File(it, "diagnostics")) }
        ?: DiagnosticsOnFailureRule()

    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val packageName = InstrumentationRegistry.getInstrumentation().context.packageName
    private lateinit var scenario: ActivityScenario<FixtureActivity>

    @Before
    fun launch() {
        scenario = ActivityScenario.launch(FixtureActivity::class.java)
        // A slow emulator can list the fixture's views before its window accepts input; touches then
        // reach the system's input sink instead, so fail here rather than in a later gesture.
        assertTrue(waitForWindowFocus(), "FixtureActivity's window never received input focus")
        device.wait(androidx.test.uiautomator.Until.hasObject(By.text("Save")), 5_000)
    }

    private fun waitForWindowFocus(): Boolean {
        val deadline = SystemClock.uptimeMillis() + 10_000
        while (SystemClock.uptimeMillis() < deadline) {
            var focused = false
            scenario.onActivity { focused = it.hasWindowFocus() }
            if (focused) return true
            SystemClock.sleep(100)
        }
        return false
    }

    @After
    fun close() {
        scenario.close()
    }

    @Test
    fun snapshotFindsTheScreenAndTapTargets() {
        val elements = AccessibilitySnapshot.capture(packageName = packageName)
        val save = assertNotNull(elements.firstOrNull { it.matches(id = "button1") })
        assertEquals("Save", save.label)
        assertTrue(save.isClickable)
        assertTrue(save.frame.width > 0)
        assertEquals(save, findTapTarget(elements) { it.matches(text = "Save") })
        assertTrue(elements.any { it.isPassword })
        assertTrue(AccessibilitySnapshot.capture(packageName = "com.example.absent").isEmpty())
    }

    @Test
    fun espressoWaitsForDelayedViews() {
        waitUntilDisplayed(withText("Loaded"))
        waitUntilNotDisplayed(withText("Missing"), timeout = 100.milliseconds)
        assertFailsWith<androidx.test.espresso.PerformException> {
            waitUntilDisplayed(withText("Missing"), timeout = 200.milliseconds)
        }
    }

    @Test
    fun objectQueriesRejectAmbiguityAndVerifyText() {
        assertEquals("Save", device.uniqueObject(By.text("Save")).text)
        assertFailsWith<AssertionError> { device.uniqueObject(By.clazz("android.widget.EditText")) }
        assertFailsWith<AssertionError> { device.uniqueObject(By.text("Missing"), timeout = 100.milliseconds) }
        device.setTextVerified(By.res("android:id/edit"), "Ada")
        device.setTextVerified(By.res("android:id/input"), "secret")
    }

    @Test
    fun keyboardVisibilityFollowsFieldFocus() {
        assertFalse(device.isKeyboardVisible())
        scenario.onActivity { activity ->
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
    fun scrollsUntilVisibleWithinItsBudget() {
        assertNotNull(device.scrollUntilVisible(By.text("Save"), maxScrolls = 0))
        assertNull(device.scrollUntilVisible(By.text("Item 59"), maxScrolls = 0))
        assertNull(
            device.scrollUntilVisible(By.text("Item 59"), container = By.res("missing-container"), maxScrolls = 1),
        )
        assertNotNull(device.findObject(By.text("Save")))
        assertNotNull(device.scrollUntilVisible(By.text("Item 59"), direction = Direction.DOWN, maxScrolls = 20))
        assertNotNull(
            device.scrollUntilVisible(
                By.text("Save"),
                container = By.scrollable(true),
                direction = Direction.UP,
                maxScrolls = 20,
            ),
        )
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
    fun diagnosticsAreWrittenOnFailure() {
        val directory = File(InstrumentationRegistry.getInstrumentation().context.cacheDir, "diagnostics-test")
        directory.deleteRecursively()
        val rule = DiagnosticsOnFailureRule(directory)
        val failing = object : Statement() {
            override fun evaluate(): Unit = throw IllegalStateException("boom")
        }
        assertFailsWith<IllegalStateException> {
            rule.apply(failing, Description.createTestDescription(DeviceHelpersTest::class.java, "fails[1]")).evaluate()
        }
        assertTrue(File(directory, "DeviceHelpersTest/fails_1_.png").length() > 0)
        assertTrue(File(directory, "DeviceHelpersTest/fails_1_.xml").readText().contains("Save"))
    }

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
    fun readsInstrumentationArguments() {
        assertNull(instrumentationArgument("testcommons.absent"))
    }

    @Test
    fun aFailureWithNoSystemDialogIsNotRetried() {
        val pkg = InstrumentationRegistry.getInstrumentation().targetContext.packageName
        assertFalse(device.answerSystemDialog(pkg))
        var runs = 0
        assertFailsWith<IllegalStateException> {
            answeringSystemDialog {
                runs++
                throw IllegalStateException("not found")
            }
        }
        assertEquals(1, runs)
        assertEquals("ok", answeringSystemDialog { "ok" })
    }
}
