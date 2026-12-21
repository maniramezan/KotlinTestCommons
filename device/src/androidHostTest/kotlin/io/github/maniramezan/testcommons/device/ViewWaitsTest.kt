package io.github.maniramezan.testcommons.device

import android.app.Activity
import android.os.Looper
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.test.espresso.PerformException
import androidx.test.espresso.UiController
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import androidx.test.espresso.matcher.ViewMatchers.withText
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.assertContains
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import java.time.Duration as JavaDuration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ViewWaitsTest {
    /** Runs the main looper on Robolectric's clock, counting the pauses between checks. */
    private class LooperController : UiController {
        var pauses = 0

        override fun injectMotionEvent(event: MotionEvent): Boolean = false

        override fun injectKeyEvent(event: KeyEvent): Boolean = false

        override fun injectString(text: String): Boolean = false

        override fun loopMainThreadUntilIdle() {
            shadowOf(Looper.getMainLooper()).idle()
        }

        override fun loopMainThreadForAtLeast(millis: Long) {
            pauses++
            shadowOf(Looper.getMainLooper()).idleFor(JavaDuration.ofMillis(millis))
        }
    }

    private val controller = LooperController()
    private val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val delayed = TextView(activity).apply {
        text = "Loaded"
        visibility = View.GONE
    }
    private val root = LinearLayout(activity).apply {
        addView(TextView(activity).apply { text = "Shown" })
        addView(delayed)
        activity.setContentView(this)
    }

    @Test
    fun waitsForADelayedViewWhileTheMainThreadRuns() {
        root.postDelayed({ delayed.visibility = View.VISIBLE }, 120)
        waitForView(withText("Loaded"), 1_000.milliseconds, 50.milliseconds, displayed = true).perform(controller, root)
        assertTrue(controller.pauses in 2..4, "paused ${controller.pauses} times")
    }

    @Test
    fun waitsForAViewToGo() {
        delayed.visibility = View.VISIBLE
        root.postDelayed({ delayed.visibility = View.GONE }, 80)
        waitForView(
            withText("Loaded"),
            1_000.milliseconds,
            20.milliseconds,
            displayed = false,
        ).perform(controller, root)
    }

    @Test
    fun aViewHiddenAtTheDeadlineTimesOut() {
        val action = waitForView(withText("Loaded"), 200.milliseconds, 50.milliseconds, displayed = true)
        val failure = assertFailsWith<PerformException> { action.perform(controller, root) }
        assertContains(failure.message.orEmpty(), "wait up to 200ms for a displayed view")
        assertContains(action.description, "Loaded")
        assertTrue(action.constraints.matches(root.rootView))
    }

    @Test
    fun aDisplayedViewTimesOutWaitingForItToGo() {
        val action = waitForView(withText("Shown"), Duration.ZERO, 50.milliseconds, displayed = false)
        val failure = assertFailsWith<PerformException> { action.perform(controller, root) }
        assertContains(failure.message.orEmpty(), "for no displayed view")
    }

    @Test
    fun rejectsNegativeTimeoutsAndSubMillisecondIntervals() {
        assertFailsWith<IllegalArgumentException> { waitForView(isRoot(), (-1).milliseconds, 50.milliseconds, true) }
        assertFailsWith<IllegalArgumentException> { waitForView(isRoot(), 1.milliseconds, Duration.ZERO, true) }
    }
}
