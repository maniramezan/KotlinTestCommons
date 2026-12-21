package io.github.maniramezan.testcommons.device

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@RunWith(AndroidJUnit4::class)
class PermissionsDeviceTest {
    private val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    @Test
    fun noPermissionDialogIsNotAnswered() {
        assertFalse(device.answerPermissionDialog(allow = true, timeout = Duration.ZERO))
        assertFalse(device.answerPermissionDialog(allow = false, timeout = Duration.ZERO))
        assertFailsWith<IllegalArgumentException> {
            device.answerPermissionDialog(allow = true, timeout = (-1).milliseconds)
        }
    }

    @Test
    fun invalidNamesAreRejectedBeforeAnyChange() {
        assertFailsWith<IllegalArgumentException> { grantPermissions("not a permission") }
        assertFailsWith<IllegalArgumentException> {
            revokePermissions("android.permission.CAMERA", packageName = "not a package")
        }
    }

    @Test
    fun aPermissionThePackageDoesNotRequestIsNotGranted() {
        assertFailsWith<SecurityException> { grantPermissions("android.permission.READ_CALENDAR") }
    }
}
