package io.github.maniramezan.testcommons.device

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class LaunchDeviceTest {
    @Test
    fun launchesTheTargetAppWithAConfiguredIntent() {
        launchTargetApp { putExtra("greeting", "Hi") }.use { scenario ->
            scenario.onActivity { activity ->
                assertTrue(activity is FixtureActivity)
                assertEquals("Hi", activity.intent.getStringExtra("greeting"))
            }
        }
    }

    @Test
    fun opensDeepLinksInTheTargetApp() {
        val uri = Uri.parse("testcommons://fixture/items/42")
        launchDeepLink(uri).use { scenario ->
            scenario.onActivity { activity ->
                assertTrue(activity is FixtureActivity)
                assertEquals(uri, activity.intent.data)
            }
        }
        assertFailsWith<IllegalStateException> { launchDeepLink(Uri.parse("testcommons://unknown")) }
    }
}
