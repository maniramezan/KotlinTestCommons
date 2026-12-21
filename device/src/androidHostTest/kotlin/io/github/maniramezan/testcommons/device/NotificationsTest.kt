package io.github.maniramezan.testcommons.device

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NotificationsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Before
    fun createChannel() {
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Downloads", NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    @Test
    fun returnsTheMatchingNotification() {
        post(1, "Started", "Report")
        post(2, "Complete", "Photos")
        val found = waitForNotification { it.title == "Complete" }
        assertEquals(2, found.id)
        assertEquals("Photos", found.text)
        assertEquals(CHANNEL, found.notification.channelId)
    }

    @Test
    fun missingContentReadsAsNull() {
        post(1, title = null, text = null)
        val found = waitForNotification { it.id == 1 }
        assertNull(found.title)
        assertNull(found.text)
    }

    @Test
    fun keepsCheckingUntilTheNotificationIsPosted() {
        post(1, "Started")
        val found = waitForNotification { candidate ->
            if (candidate.id == 1) post(2, "Complete")
            candidate.title == "Complete"
        }
        assertEquals(2, found.id)
    }

    @Test
    fun aMissingNotificationFailsListingTheActiveOnes() {
        post(7, "Started")
        val failure = assertFailsWith<AssertionError> {
            waitForNotification(timeout = 20.milliseconds, pollInterval = 5.milliseconds) { it.title == "Complete" }
        }
        assertContains(failure.message.orEmpty(), "id=7")
        assertContains(failure.message.orEmpty(), "Started")
    }

    @Test
    fun severalMatchesFail() {
        post(1, "Complete")
        post(2, "Complete")
        val failure = assertFailsWith<AssertionError> { waitForNotification { it.title == "Complete" } }
        assertContains(failure.message.orEmpty(), "found 2")
    }

    @Test
    fun waitsUntilMatchingNotificationsAreCanceled() {
        post(1, "Started")
        post(2, "Unrelated")
        var checks = 0
        waitUntilNotificationGone { candidate ->
            val matches = candidate.id == 1
            if (matches) {
                checks++
                if (checks == 2) manager.cancel(1)
            }
            matches
        }
        assertEquals(2, checks)
        assertEquals(listOf(2), manager.activeNotifications.map { it.id })
    }

    @Test
    fun aRemainingNotificationFails() {
        post(3, "Ongoing")
        val failure = assertFailsWith<AssertionError> {
            waitUntilNotificationGone(timeout = 20.milliseconds, pollInterval = 5.milliseconds) { it.id == 3 }
        }
        assertContains(failure.message.orEmpty(), "Ongoing")
    }

    @Test
    fun rejectsInvalidBudgets() {
        assertFailsWith<IllegalArgumentException> { waitForNotification(timeout = (-1).milliseconds) { true } }
        assertFailsWith<IllegalArgumentException> { waitUntilNotificationGone(pollInterval = Duration.ZERO) { true } }
    }

    private fun post(id: Int, title: String?, text: String? = null) {
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .build()
        manager.notify(id, notification)
    }

    private companion object {
        const val CHANNEL = "downloads"
    }
}
