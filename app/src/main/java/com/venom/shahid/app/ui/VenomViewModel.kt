package com.venom.shahid.app.ui

import android.app.Application
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.venom.shahid.app.VenomApplication
import com.venom.shahid.app.ai.ChatTurn
import com.venom.shahid.app.ai.LiveVoiceState
import com.venom.shahid.app.data.local.CallAnnouncementEntity
import com.venom.shahid.app.data.local.ChatMessageEntity
import com.venom.shahid.app.data.local.ContactEntity
import com.venom.shahid.app.data.local.DownloadItemEntity
import com.venom.shahid.app.data.local.SafetyAlertEntity
import com.venom.shahid.app.data.local.WhatsAppMessageEntity
import com.venom.shahid.app.data.prefs.AiProviderPreset
import com.venom.shahid.app.data.prefs.AppSettings
import com.venom.shahid.app.data.prefs.BotIdentity
import com.venom.shahid.app.data.prefs.ProviderConfig
import com.venom.shahid.app.data.prefs.UserProfile
import com.venom.shahid.app.data.prefs.VoiceConfig
import com.venom.shahid.app.receiver.CallStateManager
import com.venom.shahid.app.service.VenomVoiceService
import com.venom.shahid.app.util.PromptBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AsyncStatus {
    data object Idle : AsyncStatus
    data object Loading : AsyncStatus
    data class Success(val message: String) : AsyncStatus
    data class Error(val message: String) : AsyncStatus
}

class VenomViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as VenomApplication
    private val prefs = app.preferences
    private val db = app.database

    val botIdentity: StateFlow<BotIdentity> = prefs.botIdentityFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BotIdentity())

    val appSettings: StateFlow<AppSettings> = prefs.appSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val userProfile: StateFlow<UserProfile> = prefs.userProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())

    val voiceConfig: StateFlow<VoiceConfig> = prefs.voiceConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VoiceConfig())

    val contacts: StateFlow<List<ContactEntity>> = db.contactDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = db.chatMessageDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadItemEntity>> = db.downloadDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val callAnnouncements: StateFlow<List<CallAnnouncementEntity>> = db.callAnnouncementDao().observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSafetyAlerts: StateFlow<List<SafetyAlertEntity>> = db.safetyAlertDao().observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveVoiceState: StateFlow<LiveVoiceState> = VenomVoiceService.liveVoiceState
    val isCallActive: StateFlow<Boolean> = CallStateManager.isCallActive

    private val _chatStatus = MutableStateFlow<AsyncStatus>(AsyncStatus.Idle)
    val chatStatus: StateFlow<AsyncStatus> = _chatStatus.asStateFlow()

    private val _fetchedModels = MutableStateFlow<List<String>>(emptyList())
    val fetchedModels: StateFlow<List<String>> = _fetchedModels.asStateFlow()

    private val _modelsFetchStatus = MutableStateFlow<AsyncStatus>(AsyncStatus.Idle)
    val modelsFetchStatus: StateFlow<AsyncStatus> = _modelsFetchStatus.asStateFlow()

    private val _summaryStatus = MutableStateFlow<AsyncStatus>(AsyncStatus.Idle)
    val summaryStatus: StateFlow<AsyncStatus> = _summaryStatus.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun observeProviderConfig(preset: AiProviderPreset): Flow<ProviderConfig> =
        prefs.observeProviderConfig(preset)

    fun observeContact(id: Long): Flow<ContactEntity?> = db.contactDao().observeById(id)
    fun observeWhatsAppMessages(contactId: Long): Flow<List<WhatsAppMessageEntity>> =
        db.whatsAppMessageDao().observeForContact(contactId)
    fun observeSafetyAlerts(contactId: Long): Flow<List<SafetyAlertEntity>> =
        db.safetyAlertDao().observeForContact(contactId)

    fun saveBotIdentity(name: String, gender: String) {
        viewModelScope.launch {
            prefs.saveBotIdentity(name, gender)
            showMessage("Bot identity saved as ${name.trim().ifBlank { "Venom" }}")
        }
    }

    fun completePermissionOnboarding() {
        viewModelScope.launch {
            prefs.setPermissionsOnboardingDone(true)
        }
    }

    fun reopenPermissionOnboarding() {
        viewModelScope.launch {
            prefs.setPermissionsOnboardingDone(false)
        }
    }

    fun toggleVenomAssistant() {
        val currentlyActive = appSettings.value.venomActive
        if (currentlyActive) {
            VenomVoiceService.stopAll(app)
            showMessage("Venom deactivated")
        } else {
            VenomVoiceService.startAssistant(app)
            showMessage("Venom is now active")
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setGlobalLongTermMemory(enabled: Boolean) {
        viewModelScope.launch { prefs.setGlobalLongTermMemory(enabled) }
    }

    fun setCallAnnouncerEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setCallAnnouncerEnabled(enabled) }
    }

    fun setWhatsAppAutoReplyEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setWhatsAppAutoReplyEnabled(enabled) }
    }

    fun saveUserProfile(profile: UserProfile) {
        viewModelScope.launch {
            prefs.saveUserProfile(profile)
            showMessage("Personal information saved")
        }
    }

    fun saveVoiceConfig(config: VoiceConfig) {
        viewModelScope.launch {
            prefs.saveVoiceConfig(config)
            showMessage("Gemini Live voice configuration saved")
        }
    }

    fun startLiveVoice() {
        if (isCallActive.value) {
            showMessage("Cannot start voice during an active phone call")
            return
        }
        VenomVoiceService.startVoice(app)
    }

    fun endLiveVoice() {
        VenomVoiceService.stopAll(app)
    }

    fun toggleLiveMic() {
        if (isCallActive.value) {
            showMessage("Microphone is paused while on a phone call")
            return
        }
        VenomVoiceService.toggleMic(app)
    }

    fun saveContact(contact: ContactEntity) {
        viewModelScope.launch {
            if (contact.id == 0L) {
                db.contactDao().insert(contact)
                showMessage("Contact added")
            } else {
                db.contactDao().update(contact)
                showMessage("Contact updated")
            }
        }
    }

    fun deleteContact(contact: ContactEntity) {
        viewModelScope.launch {
            db.whatsAppMessageDao().deleteForContact(contact.id)
            db.contactDao().delete(contact)
            showMessage("Contact deleted")
        }
    }

    fun clearContactMemory(contactId: Long) {
        viewModelScope.launch {
            db.whatsAppMessageDao().clearMemoryForContact(contactId)
            showMessage("Long-term memory cleared for this contact")
        }
    }

    fun generateContactSummary(contactId: Long) {
        viewModelScope.launch {
            _summaryStatus.value = AsyncStatus.Loading
            val contact = db.contactDao().getById(contactId)
            if (contact == null) {
                _summaryStatus.value = AsyncStatus.Error("Contact not found")
                return@launch
            }
            val messages = db.whatsAppMessageDao().getAllForContact(contactId)
            if (messages.isEmpty()) {
                _summaryStatus.value = AsyncStatus.Error("No conversation history yet to summarize.")
                return@launch
            }
            val provider = prefs.getActiveProviderConfig()
            val transcript = messages.joinToString("\n") { m ->
                val who = if (m.isFromBot) "Venom" else contact.fullName
                "$who: ${m.messageText}"
            }
            val summaryPrompt = buildString {
                appendLine("Summarize this WhatsApp conversation with ${contact.fullName} clearly in 3 concise sections:")
                appendLine("1. What was discussed")
                appendLine("2. What ${contact.fullName} said")
                appendLine("3. Requirements or action items asked")
                appendLine()
                appendLine("Conversation:")
                append(transcript)
            }

            val result = app.aiClient.sendChatCompletion(
                config = provider,
                systemPrompt = "You are a precise assistant that writes clear structured conversation summaries.",
                turns = listOf(ChatTurn(role = "user", text = summaryPrompt))
            )
            result.onSuccess { summary ->
                db.contactDao().updateSummary(contactId, summary, System.currentTimeMillis())
                _summaryStatus.value = AsyncStatus.Success("Summary updated")
            }.onFailure { err ->
                _summaryStatus.value = AsyncStatus.Error(err.message ?: "Failed to generate summary")
            }
        }
    }

    fun saveProviderConfig(config: ProviderConfig) {
        viewModelScope.launch {
            prefs.saveProviderConfig(config)
            showMessage("${config.preset.displayName} configuration saved")
        }
    }

    fun fetchModels(config: ProviderConfig) {
        viewModelScope.launch {
            _modelsFetchStatus.value = AsyncStatus.Loading
            val result = app.aiClient.fetchModels(config)
            result.onSuccess { models ->
                _fetchedModels.value = models
                _modelsFetchStatus.value = AsyncStatus.Success("Loaded ${models.size} models")
            }.onFailure { err ->
                _modelsFetchStatus.value = AsyncStatus.Error(err.message ?: "Failed to fetch models")
            }
        }
    }

    fun sendChatMessage(
        text: String,
        attachedImageUri: Uri?,
        generateImageMode: Boolean
    ) {
        val trimmed = text.trim()
        if (trimmed.isBlank() && attachedImageUri == null) return

        viewModelScope.launch {
            _chatStatus.value = AsyncStatus.Loading
            val provider = prefs.getActiveProviderConfig()
            val identity = prefs.botIdentityFlow.first()
            val profile = prefs.userProfileFlow.first()

            db.chatMessageDao().insert(
                ChatMessageEntity(
                    role = "user",
                    content = if (trimmed.isBlank()) "Analyze this attached photo" else trimmed,
                    attachedImageUri = attachedImageUri?.toString(),
                    providerUsed = provider.preset.displayName
                )
            )

            if (generateImageMode) {
                val imgRes = app.aiClient.generateImage(provider, trimmed.ifBlank { "Abstract digital art" })
                imgRes.onSuccess { imageUrl ->
                    db.chatMessageDao().insert(
                        ChatMessageEntity(
                            role = "assistant",
                            content = "Generated image for: $trimmed",
                            generatedImageUrl = imageUrl,
                            providerUsed = provider.preset.displayName
                        )
                    )
                    _chatStatus.value = AsyncStatus.Success("Image generated")
                }.onFailure { err ->
                    val msg = err.message ?: "Image generation failed"
                    db.chatMessageDao().insert(
                        ChatMessageEntity(
                            role = "error",
                            content = "Image generation error: $msg",
                            providerUsed = provider.preset.displayName
                        )
                    )
                    _chatStatus.value = AsyncStatus.Error(msg)
                }
                return@launch
            }

            val base64Img: String? = attachedImageUri?.let { uri ->
                withContext(Dispatchers.IO) {
                    runCatching {
                        app.contentResolver.openInputStream(uri)?.use { stream ->
                            Base64.encodeToString(stream.readBytes(), Base64.NO_WRAP)
                        }
                    }.getOrNull()
                }
            }

            val recent = db.chatMessageDao().getRecent(14).reversed()
            val turns = recent.filter { it.role == "user" || it.role == "assistant" }.mapIndexed { idx, m ->
                val isLast = idx == recent.lastIndex
                ChatTurn(
                    role = m.role,
                    text = m.content,
                    base64Image = if (isLast) base64Img else null
                )
            }

            val systemPrompt = PromptBuilder.buildChatSystemPrompt(identity, profile)
            val result = app.aiClient.sendChatCompletion(provider, systemPrompt, turns)
            result.onSuccess { reply ->
                db.chatMessageDao().insert(
                    ChatMessageEntity(
                        role = "assistant",
                        content = reply,
                        providerUsed = provider.preset.displayName
                    )
                )
                _chatStatus.value = AsyncStatus.Success("Reply received")
            }.onFailure { err ->
                val msg = err.message ?: "Chat request failed"
                db.chatMessageDao().insert(
                    ChatMessageEntity(
                        role = "error",
                        content = "Error: $msg",
                        providerUsed = provider.preset.displayName
                    )
                )
                _chatStatus.value = AsyncStatus.Error(msg)
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            db.chatMessageDao().clearAll()
            showMessage("Chat history cleared")
        }
    }

    fun downloadImage(url: String) {
        app.downloadManager.downloadImage(url)
        showMessage("Download started — check Downloads tab")
    }

    fun deleteDownloadRecord(id: Long) {
        viewModelScope.launch { db.downloadDao().deleteById(id) }
    }
}
