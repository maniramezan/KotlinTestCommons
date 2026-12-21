package io.github.maniramezan.testcommons.device

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class NotificationsDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Before
    fun allowNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        }
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Downloads", NotificationManager.IMPORTANCE_LOW),
        )
    }

    @After
    fun removeChannel() {
        manager.cancelAll()
        manager.deleteNotificationChannel(CHANNEL)
    }

    @Test
    fun observesPostedAndCanceledNotifications() {
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Complete")
            .setContentText("Photos")
            .build()
        manager.notify(42, notification)
        val found = waitForNotification { it.title == "Complete" }
        assertEquals(42, found.id)
        assertEquals("Photos", found.text)
        clearNotifications()
        waitUntilNotificationGone { it.id == 42 }
    }

    private companion object {
        const val CHANNEL = "downloads"
    }
}
