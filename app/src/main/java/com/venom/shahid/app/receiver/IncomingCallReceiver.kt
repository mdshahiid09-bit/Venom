package com.venom.shahid.app.receiver

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.speech.tts.TextToSpeech
import android.telephony.TelephonyManager
import com.venom.shahid.app.VenomApplication
import com.venom.shahid.app.data.local.CallAnnouncementEntity
import com.venom.shahid.app.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

class IncomingCallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return

        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                CallStateManager.setCallActive(true)
                @Suppress("DEPRECATION")
                val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER).orEmpty()
                val pendingResult = goAsync()
                scope.launch {
                    try {
                        val app = VenomApplication.instance
                        val settings = app.preferences.appSettingsFlow.first()
                        if (settings.callAnnouncerEnabled) {
                            val callerLabel = resolveCallerName(context, incomingNumber)
                            CallStateManager.setLastCaller(callerLabel)
                            app.database.callAnnouncementDao().insert(
                                CallAnnouncementEntity(
                                    callerLabel = callerLabel,
                                    rawNumber = incomingNumber.ifBlank { "Private / Hidden" }
                                )
                            )
                            announceWithTts(context.applicationContext, "Incoming call from $callerLabel")
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                // Active call in progress: strictly pause all AI mic & audio.
                CallStateManager.setCallActive(true)
                stopTts()
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                CallStateManager.setCallActive(false)
                stopTts()
            }
        }
    }

    private suspend fun resolveCallerName(context: Context, rawNumber: String): String {
        if (rawNumber.isBlank()) return "Unknown caller"
        val normalizedIncoming = rawNumber.filter { it.isDigit() }.takeLast(10)

        // 1. Check Venom Contacts first
        val venomContacts = VenomApplication.instance.database.contactDao().getFavourites()
        val matchedVenom = venomContacts.firstOrNull {
            val digits = it.phoneNumber.filter { ch -> ch.isDigit() }.takeLast(10)
            digits.isNotEmpty() && digits == normalizedIncoming
        }
        if (matchedVenom != null) return matchedVenom.fullName

        // 2. Check Android Contacts if READ_CONTACTS is granted
        if (PermissionHelper.isGranted(context, Manifest.permission.READ_CONTACTS)) {
            runCatching {
                val uri = Uri.withAppendedPath(
                    ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                    Uri.encode(rawNumber)
                )
                context.contentResolver.query(
                    uri,
                    arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val name = cursor.getString(0)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return rawNumber
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        @Volatile
        private var tts: TextToSpeech? = null

        private fun announceWithTts(appContext: Context, text: String) {
            stopTts()
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "venom_call_announce")
                }
            }
        }

        private fun stopTts() {
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
        }
    }
}
