package io.github.maniramezan.testcommons.device

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class AccessibilitySnapshotDeviceTest {
    private val fixture = FixtureRule()

    @get:Rule
    val rules: RuleChain = withDiagnostics(fixture)

    private val packageName = InstrumentationRegistry.getInstrumentation().context.packageName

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
}
