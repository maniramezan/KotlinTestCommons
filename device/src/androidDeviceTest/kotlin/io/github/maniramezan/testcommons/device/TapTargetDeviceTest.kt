package io.github.maniramezan.testcommons.device

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import io.github.maniramezan.testcommons.Frame
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class TapTargetDeviceTest {
    private val fixture = FixtureRule()

    @get:Rule
    val rules: RuleChain = withDiagnostics(fixture)

    private val packageName = InstrumentationRegistry.getInstrumentation().context.packageName

    @Test
    fun tapsTheResolvedTarget() {
        val elements = AccessibilitySnapshot.capture(packageName = packageName)
        val save = assertNotNull(findTapTarget(elements) { it.matches(text = "Save") })
        assertTrue(fixture.device.tap(save))
        assertTrue(fixture.device.wait(Until.hasObject(By.text("Saved")), 5_000))
    }

    @Test
    fun anEmptyFrameIsNotTapped() {
        val save = AccessibilitySnapshot.capture(packageName = packageName).first { it.matches(text = "Save") }
        val empty = AccessibilityElement(
            resourceName = save.resourceName,
            text = save.text,
            contentDescription = save.contentDescription,
            hintText = save.hintText,
            className = save.className,
            packageName = save.packageName,
            frame = Frame(save.frame.left, save.frame.top, save.frame.left, save.frame.top),
            isEnabled = true,
            isVisibleToUser = true,
            isClickable = true,
            isLongClickable = false,
            isPassword = false,
            isFocused = false,
            isSelected = false,
            isChecked = false,
            isScrollable = false,
            depth = save.depth,
            clickableAncestor = null,
        )
        assertFalse(fixture.device.tap(empty))
        assertTrue(fixture.device.hasObject(By.text("Idle")))
    }
}
