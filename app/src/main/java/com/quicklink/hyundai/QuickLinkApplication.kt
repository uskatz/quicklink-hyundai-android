package com.quicklink.hyundai

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class QuickLinkApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_WIDGET_STATUS,
                "Widget Command Status",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Quick confirmation when a home screen widget locks, unlocks, or starts your Hyundai."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_WIDGET_STATUS = "quicklink_widget_status"
    }
}
