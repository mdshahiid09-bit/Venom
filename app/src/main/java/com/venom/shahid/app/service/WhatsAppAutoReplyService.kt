package com.venom.shahid.app.service

import android.app.Notification
import android.app.NotificationManager
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.venom.shahid.app.R
import com.venom.shahid.app.VenomApplication
import com.venom.shahid.app.ai.ChatTurn
import com.venom.shahid.app.data.local.ContactEntity
import com.venom.shahid.app.data.local.SafetyAlertEntity
import com.venom.shahid.app.data.local.WhatsAppMessageEntity
import com.venom.shahid.app.receiver.CallStateManager
import com.venom.shahid.app.util.FraudAction
import com.venom.shahid.app.util.FraudDetector
import com.venom.shahid.app.util.PromptBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class WhatsAppAutoReplyService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val recentProcessedKeys = ConcurrentHashMap<String, Long>()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName != WHATSAPP_PKG && sbn.packageName != WHATSAPP_BUSINESS_PKG) return
        if (CallStateManager.isCallActive.value) return

        val notification = sbn.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val isGroup = extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)
        if (title.isBlank() || text.isBlank() || isGroup) return
        if (title.contains(":") && title.contains("(")) return // Heuristic filter for WhatsApp group headers

        val replyAction = findReplyAction(notification) ?: return

        // Deduplicate rapid repeated notification updates for identical message
        val dedupeKey = "$title|$text"
        val now = System.currentTimeMillis()
        val lastSeen = recentProcessedKeys[dedupeKey]
        if (lastSeen != null && (now - lastSeen) < 8_000L) return
        recentProcessedKeys[dedupeKey] = now

        scope.launch {
            handleIncomingWhatsAppMessage(title, text, replyAction)
        }
    }

    private suspend fun handleIncomingWhatsAppMessage(
        senderTitle: String,
        messageText: String,
        replyAction: Notification.Action
    ) {
        val app = VenomApplication.instance
        val settings = app.preferences.appSettingsFlow.first()
        if (!settings.venomActive || !settings.whatsAppAutoReplyEnabled) return

        val favourites = app.database.contactDao().getFavourites()
        val matchedContact = matchFavouriteContact(senderTitle, favourites) ?: return

        val identity = app.preferences.botIdentityFlow.first()
        val botTag = "[${identity.botName}]: "

        // Avoid replying to our own tagged message if echoed
        if (messageText.startsWith(botTag)) return

        val fraudResult = FraudDetector.scan(messageText)

        // Log incoming message
        app.database.whatsAppMessageDao().insert(
            WhatsAppMessageEntity(
                contactId = matchedContact.id,
                senderName = matchedContact.fullName,
                messageText = messageText,
                isFromBot = false,
                isFlaggedFraud = fraudResult.action != FraudAction.SAFE
            )
        )

        if (fraudResult.action != FraudAction.SAFE) {
            val taggedWarning = "$botTag${fraudResult.safeReplyBody}"
            sendRemoteReply(replyAction, taggedWarning)
            app.database.whatsAppMessageDao().insert(
                WhatsAppMessageEntity(
                    contactId = matchedContact.id,
                    senderName = identity.botName,
                    messageText = taggedWarning,
                    isFromBot = true,
                    isFlaggedFraud = true
                )
            )
            app.database.safetyAlertDao().insert(
                SafetyAlertEntity(
                    contactId = matchedContact.id,
                    senderName = matchedContact.fullName,
                    triggerText = messageText,
                    alertType = fraudResult.alertType,
                    actionTaken = fraudResult.reason
                )
            )
            postSafetyNotification(matchedContact.fullName, fraudResult.reason)
            return
        }

        // Build AI reply using configured Chat Provider + Long-Term Memory rules
        val providerConfig = app.preferences.getActiveProviderConfig()
        if (providerConfig.apiKey.isBlank()) return

        val profile = app.preferences.userProfileFlow.first()
        val systemPrompt = PromptBuilder.buildWhatsAppSystemPrompt(identity, profile, matchedContact)

        val useMemory = matchedContact.longTermMemoryOverride ?: settings.globalLongTermMemory
        val turns = mutableListOf<ChatTurn>()
        if (useMemory) {
            val past = app.database.whatsAppMessageDao()
                .getMemoryForContact(matchedContact.id, limit = 16)
                .reversed()
            for (m in past) {
                turns.add(ChatTurn(role = if (m.isFromBot) "assistant" else "user", text = m.messageText))
            }
        } else {
            turns.add(ChatTurn(role = "user", text = messageText))
        }

        val aiResult = app.aiClient.sendChatCompletion(providerConfig, systemPrompt, turns)
        val replyBody = aiResult.getOrNull()?.trim() ?: return
        val taggedReply = "$botTag$replyBody"

        if (sendRemoteReply(replyAction, taggedReply)) {
            app.database.whatsAppMessageDao().insert(
                WhatsAppMessageEntity(
                    contactId = matchedContact.id,
                    senderName = identity.botName,
                    messageText = taggedReply,
                    isFromBot = true
                )
            )
        }
    }

    private fun matchFavouriteContact(senderTitle: String, favourites: List<ContactEntity>): ContactEntity? {
        val cleanTitle = senderTitle.trim()
        val titleDigits = cleanTitle.filter { it.isDigit() }.takeLast(10)
        return favourites.firstOrNull { contact ->
            val nameMatch = contact.fullName.equals(cleanTitle, ignoreCase = true)
            val contactDigits = contact.phoneNumber.filter { it.isDigit() }.takeLast(10)
            val phoneMatch = titleDigits.length >= 7 && contactDigits.isNotEmpty() && titleDigits == contactDigits
            nameMatch || phoneMatch
        }
    }

    private fun findReplyAction(notification: Notification): Notification.Action? {
        val actions = notification.actions ?: return null
        return actions.firstOrNull { action ->
            action.remoteInputs?.isNotEmpty() == true && action.actionIntent != null
        }
    }

    private fun sendRemoteReply(action: Notification.Action, replyText: String): Boolean {
        return runCatching {
            val remoteInputs = action.remoteInputs ?: return false
            val intent = Intent()
            val bundle = Bundle()
            for (input in remoteInputs) {
                bundle.putCharSequence(input.resultKey, replyText)
            }
            RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)
            action.actionIntent.send(this, 0, intent)
            true
        }.getOrDefault(false)
    }

    private fun postSafetyNotification(contactName: String, reason: String) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val notif = NotificationCompat.Builder(this, VenomApplication.CHANNEL_SAFETY_ALERTS)
            .setSmallIcon(R.drawable.ic_shield_alert)
            .setContentTitle("Venom Safety Alert: $contactName")
            .setContentText(reason)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        manager.notify((System.currentTimeMillis() % 100000).toInt(), notif)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val WHATSAPP_PKG = "com.whatsapp"
        private const val WHATSAPP_BUSINESS_PKG = "com.whatsapp.w4b"
    }
}
