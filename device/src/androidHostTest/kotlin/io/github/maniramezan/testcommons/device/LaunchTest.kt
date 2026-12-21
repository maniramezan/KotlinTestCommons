package io.github.maniramezan.testcommons.device

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LaunchTest {
    @Test
    fun deepLinksViewTheUriInTheAppInAFreshTask() {
        val uri = Uri.parse("example://items/42")
        val intent = deepLinkIntent(uri, "com.example.app")
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(uri, intent.data)
        assertEquals("com.example.app", intent.`package`)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_CLEAR_TASK != 0)
    }

    @Test
    fun anAppWithoutALauncherActivityFailsToLaunch() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val failure = assertFailsWith<IllegalStateException> { targetLaunchIntent(context) }
        assertContains(failure.message.orEmpty(), context.packageName)
    }
}
