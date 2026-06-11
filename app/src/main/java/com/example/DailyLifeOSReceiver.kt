package com.example

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class DailyLifeOSReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val channelId = "daily_life_os_reminders"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Daily Productivity Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders to plan your day with Daily Life OS"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // built-in friendly notification icon
            .setContentTitle("Daily Life OS 🚀")
            .setContentText("Plan your day with Daily Life OS 🚀")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        try {
            notificationManager.notify(101, builder.build())
        } catch (e: SecurityException) {
            // Permission checked on app start, but catch safely just in case
        }
    }
}
