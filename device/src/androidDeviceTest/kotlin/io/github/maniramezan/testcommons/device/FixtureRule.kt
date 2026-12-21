package io.github.maniramezan.testcommons.device

import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import java.io.File
import kotlin.test.assertTrue

/** Launches [FixtureActivity] before each test, waits until it takes input, and closes it afterward. */
class FixtureRule : ExternalResource() {
    val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    lateinit var scenario: ActivityScenario<FixtureActivity>
        private set

    override fun before() {
        scenario = ActivityScenario.launch(FixtureActivity::class.java)
        // A slow emulator can list the fixture's views before its window accepts input; touches then
        // reach the system's input sink instead, so fail here rather than in a later gesture.
        assertTrue(waitForWindowFocus(), "FixtureActivity's window never received input focus")
        device.wait(Until.hasObject(By.text("Save")), 5_000)
    }

    override fun after() {
        scenario.close()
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
}

/**
 * Wraps [fixture] in diagnostics that run while the fixture is still on screen.
 *
 * AGP pulls the runner's additional test output directory before uninstalling the test APK, so CI
 * keeps the failure screenshot and hierarchy; the rule's default directory is removed with the APK.
 */
fun withDiagnostics(fixture: TestRule): RuleChain {
    val diagnostics = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        ?.let { DiagnosticsOnFailureRule(File(it, "diagnostics")) }
        ?: DiagnosticsOnFailureRule()
    return RuleChain.outerRule(fixture).around(diagnostics)
}
