package io.github.maniramezan.testcommons.device

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds

@RunWith(AndroidJUnit4::class)
class ObjectQueriesDeviceTest {
    private val fixture = FixtureRule()

    @get:Rule
    val rules: RuleChain = withDiagnostics(fixture)

    private val device get() = fixture.device

    @Test
    fun objectQueriesRejectAmbiguityAndVerifyText() {
        assertEquals("Save", device.uniqueObject(By.text("Save")).text)
        assertFailsWith<AssertionError> { device.uniqueObject(By.clazz("android.widget.EditText")) }
        assertFailsWith<AssertionError> { device.uniqueObject(By.text("Missing"), timeout = 100.milliseconds) }
        device.setTextVerified(By.res("android:id/edit"), "Ada")
        device.setTextVerified(By.res("android:id/input"), "secret")
    }

    @Test
    fun waitsUntilAnObjectIsGone() {
        device.waitUntilGone(By.text("Missing"), timeout = 100.milliseconds)
        assertFailsWith<AssertionError> { device.waitUntilGone(By.text("Save"), timeout = 100.milliseconds) }
        device.uniqueObject(By.text("Save")).click()
        device.waitUntilGone(By.text("Idle"))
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
}
