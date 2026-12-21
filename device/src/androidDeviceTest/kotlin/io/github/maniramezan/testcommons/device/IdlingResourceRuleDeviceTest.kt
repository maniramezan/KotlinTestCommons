package io.github.maniramezan.testcommons.device

import android.os.Handler
import android.os.Looper
import androidx.test.espresso.Espresso
import androidx.test.espresso.IdlingResource
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class IdlingResourceRuleDeviceTest {
    private val resource = BusyResource()

    @get:Rule
    val idling = IdlingResourceRule(resource)

    @Test
    fun espressoWaitsForARegisteredResource() {
        assertFalse(resource.isIdleNow)
        Handler(Looper.getMainLooper()).postDelayed(resource::finish, 500)
        Espresso.onIdle()
        assertTrue(resource.isIdleNow)
    }

    private class BusyResource : IdlingResource {
        @Volatile
        private var idle = false

        @Volatile
        private var callback: IdlingResource.ResourceCallback? = null

        fun finish() {
            idle = true
            callback?.onTransitionToIdle()
        }

        override fun getName(): String = "IdlingResourceRuleDeviceTest"

        override fun isIdleNow(): Boolean = idle

        override fun registerIdleTransitionCallback(callback: IdlingResource.ResourceCallback?) {
            this.callback = callback
        }
    }
}
