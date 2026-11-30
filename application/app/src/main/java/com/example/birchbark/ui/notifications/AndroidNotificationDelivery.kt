package com.example.birchbark.ui.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.birchbark.model.AppNotification

/**
 * US 01.03.01, 01.03.02: Displays notifications through Android.
 *
 * Stores delivered notification IDs locally to prevent duplicate alerts.
 *
 * @param context Android context used for system notifications and local preferences.
 */
class AndroidNotificationDelivery(context: Context) {

    private val context = context.applicationContext

    private val preferences = this.context.getSharedPreferences(
        "delivered_notifications",
        Context.MODE_PRIVATE
    )

    private val channelId = "birchbark_notifications"

    /**
     * Creates the system notification channel on Android versions that require channels.
     */
    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                channelId,
                "BirchBark notifications",
                NotificationManager.IMPORTANCE_HIGH
            )

            val manager = context.getSystemService(
                NotificationManager::class.java
            )

            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Displays an unread notification if system notifications are allowed and this
     * recipient/notification ID has not already been delivered on the device.
     *
     * @param notification the inbox item to display as an Android alert.
     */
    fun show(notification: AppNotification) {

        if (notification.read || notification.id.isBlank()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = NotificationManagerCompat.from(context)

        if (!manager.areNotificationsEnabled()) return

        val key = "${notification.recipientId}:${notification.id}"

        if (preferences.getBoolean(key, false)) return

        createChannel()

        val alert = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(notification.title)
            .setContentText(notification.body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(notification.body)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .build()

        manager.notify(key, 0, alert)

        preferences.edit().putBoolean(key, true).apply()
    }
}