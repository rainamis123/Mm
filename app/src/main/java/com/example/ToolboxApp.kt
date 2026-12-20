package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.data.db.AppDatabase
import com.example.data.prefs.PreferencesRepository
import com.example.service.NightModeManager

class ToolboxApp : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var preferences: PreferencesRepository
        private set
    lateinit var nightModeManager: NightModeManager
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = AppDatabase.get(this)
        preferences = PreferencesRepository(this)
        nightModeManager = NightModeManager(this, preferences)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_SERVICE,
                    getString(R.string.notification_channel_service),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Keeps your floating shortcut ready over other apps."
                    setShowBadge(false)
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_TIMER,
                    getString(R.string.notification_channel_timer),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts when a floating countdown timer finishes."
                    enableVibration(true)
                }
            )
        }
    }

    companion object {
        const val CHANNEL_SERVICE = "toolbox_service"
        const val CHANNEL_TIMER = "toolbox_timer"

        lateinit var instance: ToolboxApp
            private set
    }
}
