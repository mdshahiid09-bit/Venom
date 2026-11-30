package com.venom.shahid.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.venom.shahid.app.ai.OpenAiCompatClient
import com.venom.shahid.app.data.local.VenomDatabase
import com.venom.shahid.app.data.prefs.VenomPreferences
import com.venom.shahid.app.util.MediaDownloadManager

class VenomApplication : Application() {

    lateinit var database: VenomDatabase
        private set
    lateinit var preferences: VenomPreferences
        private set
    lateinit var aiClient: OpenAiCompatClient
        private set
    lateinit var downloadManager: MediaDownloadManager
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = VenomDatabase.getInstance(this)
        preferences = VenomPreferences(this)
        aiClient = OpenAiCompatClient()
        downloadManager = MediaDownloadManager(this, database.downloadDao())
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val voiceChannel = NotificationChannel(
                CHANNEL_VOICE_SERVICE,
                "Venom Live Voice & Assistant",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Persistent notification while Venom assistant or live voice is active"
            }
            val alertChannel = NotificationChannel(
                CHANNEL_SAFETY_ALERTS,
                "Venom Safety Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when suspicious OTP, PIN, or payment requests are blocked"
            }
            manager.createNotificationChannel(voiceChannel)
            manager.createNotificationChannel(alertChannel)
        }
    }

    companion object {
        const val CHANNEL_VOICE_SERVICE = "venom_voice_service_channel"
        const val CHANNEL_SAFETY_ALERTS = "venom_safety_alerts_channel"

        lateinit var instance: VenomApplication
            private set
    }
}
