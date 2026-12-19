package io.github.maniramezan.testcommons.device

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.rules.ExternalResource

/**
 * Changes device settings before each test and restores every value the change replaced afterward,
 * whether the test passed or failed. A `null` argument leaves that setting alone.
 *
 * By default it only turns animations off, so tests neither wait on nor race with them:
 *
 * ```kotlin
 * @get:Rule val settings = DeviceSettingsRule(fontScale = 1.3f, darkMode = true)
 * ```
 *
 * Each setting is applied and restored as [withDeviceSettings] describes. Settings unset before the
 * test are deleted again. A process that dies during the test leaves them changed.
 *
 * @param animations Whether animations run, or `null` to leave them; `false` by default.
 * @param darkMode Whether the system uses its dark theme, or `null` to leave it.
 * @param fontScale The positive font scale, such as `1.3f`, or `null` to leave it.
 * @param landscape Whether the display is in landscape, or `null` to leave rotation.
 * @throws IllegalArgumentException when [fontScale] is not a positive finite number.
 */
public class DeviceSettingsRule(
    animations: Boolean? = false,
    darkMode: Boolean? = null,
    fontScale: Float? = null,
    landscape: Boolean? = null,
) : ExternalResource() {
    private val requested = RequestedDeviceSettings(animations, darkMode, fontScale, landscape)
    private var restore: List<String> = emptyList()

    override fun before() {
        restore = device().applyDeviceSettings(requested)
    }

    override fun after() {
        val commands = restore
        restore = emptyList()
        device().restoreDeviceSettings(commands, failure = null)
    }

    private fun device(): UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
}
