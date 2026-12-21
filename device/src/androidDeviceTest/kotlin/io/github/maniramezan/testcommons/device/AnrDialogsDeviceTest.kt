package io.github.maniramezan.testcommons.device

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

@RunWith(AndroidJUnit4::class)
class AnrDialogsDeviceTest {
    @get:Rule
    val fixture = FixtureRule()

    @Test
    fun aFailureWithNoAnrDialogIsNotRetried() {
        assertFalse(fixture.device.dismissAnrDialog())
        var runs = 0
        assertFailsWith<IllegalStateException> {
            retryingAfterAnrDialog {
                runs++
                throw IllegalStateException("not found")
            }
        }
        assertEquals(1, runs)
        assertEquals("ok", retryingAfterAnrDialog { "ok" })
    }

    @Test
    fun theWatcherSeesNoDialogWhenNoneIsOnScreen() {
        val watcher = AnrDialogWatcher()
        assertFalse(watcher.isVisible())
        assertFalse(watcher.scope().clickWait())
    }
}
