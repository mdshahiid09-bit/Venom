package com.venom.shahid.app.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.venom.shahid.app.MainActivity
import com.venom.shahid.app.R
import com.venom.shahid.app.VenomApplication
import com.venom.shahid.app.ai.GeminiLiveClient
import com.venom.shahid.app.ai.LiveVoiceState
import com.venom.shahid.app.receiver.CallStateManager
import com.venom.shahid.app.util.PromptBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class VenomVoiceService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        serviceScope.launch {
            CallStateManager.isCallActive.collect { inCall ->
                liveClient.setPausedForPhoneCall(inCall)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_VOICE -> {
                promoteToForeground("Venom Live Voice Active")
                serviceScope.launch {
                    val app = VenomApplication.instance
                    val voiceConfig = app.preferences.voiceConfigFlow.first()
                    val identity = app.preferences.botIdentityFlow.first()
                    val profile = app.preferences.userProfileFlow.first()
                    val prompt = PromptBuilder.buildVoiceSystemPrompt(identity, profile, voiceConfig.languages)
                    app.preferences.setVenomActive(true)
                    liveClient.connect(voiceConfig, prompt)
                }
            }
            ACTION_TOGGLE_MIC -> {
                if (liveClient.state.value.isMicActive) {
                    liveClient.stopMicCapture()
                } else {
                    liveClient.startMicCapture()
                }
            }
            ACTION_START_ASSISTANT -> {
                promoteToForeground("Venom Assistant Running")
                serviceScope.launch {
                    VenomApplication.instance.preferences.setVenomActive(true)
                }
            }
            ACTION_STOP_ALL -> {
                liveClient.disconnect()
                serviceScope.launch {
                    VenomApplication.instance.preferences.setVenomActive(false)
                }
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun promoteToForeground(statusText: String) {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = Intent(this, VenomVoiceService::class.java).apply {
            action = ACTION_STOP_ALL
        }
        val stopPending = PendingIntent.getService(
            this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, VenomApplication.CHANNEL_VOICE_SERVICE)
            .setSmallIcon(R.drawable.ic_venom_logo)
            .setContentTitle("Venom AI Assistant")
            .setContentText(statusText)
            .setOngoing(true)
            .setContentIntent(openPending)
            .addAction(R.drawable.ic_close, "End", stopPending)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onDestroy() {
        liveClient.disconnect()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val NOTIFICATION_ID = 7001
        const val ACTION_START_ASSISTANT = "com.venom.shahid.app.ACTION_START_ASSISTANT"
        const val ACTION_START_VOICE = "com.venom.shahid.app.ACTION_START_VOICE"
        const val ACTION_TOGGLE_MIC = "com.venom.shahid.app.ACTION_TOGGLE_MIC"
        const val ACTION_STOP_ALL = "com.venom.shahid.app.ACTION_STOP_ALL"

        val liveClient = GeminiLiveClient()
        val liveVoiceState: StateFlow<LiveVoiceState> get() = liveClient.state

        fun startAssistant(context: Context) {
            val intent = Intent(context, VenomVoiceService::class.java).apply {
                action = ACTION_START_ASSISTANT
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun startVoice(context: Context) {
            val intent = Intent(context, VenomVoiceService::class.java).apply {
                action = ACTION_START_VOICE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun toggleMic(context: Context) {
            val intent = Intent(context, VenomVoiceService::class.java).apply {
                action = ACTION_TOGGLE_MIC
            }
            context.startService(intent)
        }

        fun stopAll(context: Context) {
            val intent = Intent(context, VenomVoiceService::class.java).apply {
                action = ACTION_STOP_ALL
            }
            context.startService(intent)
        }
    }
}
