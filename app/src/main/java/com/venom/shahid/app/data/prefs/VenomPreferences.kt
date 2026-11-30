package com.venom.shahid.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.venomDataStore: DataStore<Preferences> by preferencesDataStore(name = "venom_prefs")

enum class AiProviderPreset(val displayName: String, val defaultBaseUrl: String, val defaultModel: String) {
    GEMINI("Gemini (Chat)", "https://generativelanguage.googleapis.com/v1beta/openai/", "gemini-2.5-flash"),
    GROQ("Groq", "https://api.groq.com/openai/v1/", "llama-3.3-70b-versatile"),
    OPENROUTER("OpenRouter", "https://openrouter.ai/api/v1/", "openai/gpt-4o-mini"),
    CUSTOM("Custom OpenAI-Compatible", "", "")
}

data class ProviderConfig(
    val preset: AiProviderPreset,
    val apiKey: String = "",
    val baseUrl: String = preset.defaultBaseUrl,
    val modelId: String = preset.defaultModel,
    val customModelName: String = ""
) {
    val effectiveModel: String get() = customModelName.ifBlank { modelId }
}

data class UserProfile(
    val name: String = "",
    val gender: String = "",
    val occupation: String = "",
    val age: String = "",
    val religionSelection: String = "Prefer not to say", // Prefer not to say, Muslim, Other
    val religionDetails: String = "",
    val languages: Set<String> = setOf("Hinglish")
)

data class VoiceConfig(
    val geminiApiKey: String = "",
    val primaryModel: String = "gemini-3.8-live",
    val voiceName: String = "Aoede",
    val customVoiceModelId: String = "",
    val languages: Set<String> = setOf("Hinglish"),
    val fallbackModel: String = "gemini-3.8-live-extended-thinking",
    val fallbackVoice: String = "Puck"
)

data class BotIdentity(
    val botName: String = "Venom",
    val botGender: String = "Male", // Male, Female, Other
    val setupCompleted: Boolean = false
)

data class AppSettings(
    val themeMode: String = "DARK", // DARK, LIGHT, SYSTEM
    val globalLongTermMemory: Boolean = true,
    val onboardingPermissionsDone: Boolean = false,
    val venomActive: Boolean = false,
    val callAnnouncerEnabled: Boolean = true,
    val whatsAppAutoReplyEnabled: Boolean = true,
    val activeProvider: AiProviderPreset = AiProviderPreset.GEMINI
)

class VenomPreferences(private val context: Context) {

    private object Keys {
        val BOT_NAME = stringPreferencesKey("bot_name")
        val BOT_GENDER = stringPreferencesKey("bot_gender")
        val BOT_SETUP_DONE = booleanPreferencesKey("bot_setup_done")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GLOBAL_MEMORY = booleanPreferencesKey("global_long_term_memory")
        val PERMISSIONS_DONE = booleanPreferencesKey("onboarding_permissions_done")
        val VENOM_ACTIVE = booleanPreferencesKey("venom_active")
        val CALL_ANNOUNCER = booleanPreferencesKey("call_announcer_enabled")
        val WA_AUTO_REPLY = booleanPreferencesKey("wa_auto_reply_enabled")
        val ACTIVE_PROVIDER = stringPreferencesKey("active_provider")

        val USER_NAME = stringPreferencesKey("user_name")
        val USER_GENDER = stringPreferencesKey("user_gender")
        val USER_OCCUPATION = stringPreferencesKey("user_occupation")
        val USER_AGE = stringPreferencesKey("user_age")
        val USER_RELIGION_SEL = stringPreferencesKey("user_religion_selection")
        val USER_RELIGION_DETAILS = stringPreferencesKey("user_religion_details")
        val USER_LANGUAGES = stringPreferencesKey("user_languages")

        val GEMINI_LIVE_API_KEY = stringPreferencesKey("gemini_live_api_key")
        val GEMINI_LIVE_MODEL = stringPreferencesKey("gemini_live_model")
        val GEMINI_LIVE_VOICE = stringPreferencesKey("gemini_live_voice")
        val GEMINI_LIVE_CUSTOM_VOICE = stringPreferencesKey("gemini_live_custom_voice")
        val GEMINI_LIVE_LANGUAGES = stringPreferencesKey("gemini_live_languages")
        val GEMINI_LIVE_FALLBACK_MODEL = stringPreferencesKey("gemini_live_fallback_model")
        val GEMINI_LIVE_FALLBACK_VOICE = stringPreferencesKey("gemini_live_fallback_voice")

        fun providerApiKey(p: AiProviderPreset) = stringPreferencesKey("prov_${p.name}_key")
        fun providerBaseUrl(p: AiProviderPreset) = stringPreferencesKey("prov_${p.name}_url")
        fun providerModelId(p: AiProviderPreset) = stringPreferencesKey("prov_${p.name}_model")
        fun providerCustomModel(p: AiProviderPreset) = stringPreferencesKey("prov_${p.name}_custom_model")
    }

    val botIdentityFlow: Flow<BotIdentity> = context.venomDataStore.data.map { p ->
        BotIdentity(
            botName = p[Keys.BOT_NAME] ?: "Venom",
            botGender = p[Keys.BOT_GENDER] ?: "Male",
            setupCompleted = p[Keys.BOT_SETUP_DONE] ?: false
        )
    }

    val appSettingsFlow: Flow<AppSettings> = context.venomDataStore.data.map { p ->
        val provider = runCatching {
            AiProviderPreset.valueOf(p[Keys.ACTIVE_PROVIDER] ?: AiProviderPreset.GEMINI.name)
        }.getOrDefault(AiProviderPreset.GEMINI)
        AppSettings(
            themeMode = p[Keys.THEME_MODE] ?: "DARK",
            globalLongTermMemory = p[Keys.GLOBAL_MEMORY] ?: true,
            onboardingPermissionsDone = p[Keys.PERMISSIONS_DONE] ?: false,
            venomActive = p[Keys.VENOM_ACTIVE] ?: false,
            callAnnouncerEnabled = p[Keys.CALL_ANNOUNCER] ?: true,
            whatsAppAutoReplyEnabled = p[Keys.WA_AUTO_REPLY] ?: true,
            activeProvider = provider
        )
    }

    val userProfileFlow: Flow<UserProfile> = context.venomDataStore.data.map { p ->
        val langs = (p[Keys.USER_LANGUAGES] ?: "Hinglish")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
            .ifEmpty { setOf("Hinglish") }
        UserProfile(
            name = p[Keys.USER_NAME] ?: "",
            gender = p[Keys.USER_GENDER] ?: "",
            occupation = p[Keys.USER_OCCUPATION] ?: "",
            age = p[Keys.USER_AGE] ?: "",
            religionSelection = p[Keys.USER_RELIGION_SEL] ?: "Prefer not to say",
            religionDetails = p[Keys.USER_RELIGION_DETAILS] ?: "",
            languages = langs
        )
    }

    val voiceConfigFlow: Flow<VoiceConfig> = context.venomDataStore.data.map { p ->
        val langs = (p[Keys.GEMINI_LIVE_LANGUAGES] ?: "Hinglish")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
            .ifEmpty { setOf("Hinglish") }
        VoiceConfig(
            geminiApiKey = p[Keys.GEMINI_LIVE_API_KEY] ?: "",
            primaryModel = p[Keys.GEMINI_LIVE_MODEL] ?: "gemini-3.8-live",
            voiceName = p[Keys.GEMINI_LIVE_VOICE] ?: "Aoede",
            customVoiceModelId = p[Keys.GEMINI_LIVE_CUSTOM_VOICE] ?: "",
            languages = langs,
            fallbackModel = p[Keys.GEMINI_LIVE_FALLBACK_MODEL] ?: "gemini-3.8-live-extended-thinking",
            fallbackVoice = p[Keys.GEMINI_LIVE_FALLBACK_VOICE] ?: "Puck"
        )
    }

    fun observeProviderConfig(preset: AiProviderPreset): Flow<ProviderConfig> =
        context.venomDataStore.data.map { p ->
            ProviderConfig(
                preset = preset,
                apiKey = p[Keys.providerApiKey(preset)] ?: "",
                baseUrl = p[Keys.providerBaseUrl(preset)] ?: preset.defaultBaseUrl,
                modelId = p[Keys.providerModelId(preset)] ?: preset.defaultModel,
                customModelName = p[Keys.providerCustomModel(preset)] ?: ""
            )
        }

    suspend fun getActiveProviderConfig(): ProviderConfig {
        val settings = appSettingsFlow.first()
        return observeProviderConfig(settings.activeProvider).first()
    }

    suspend fun saveBotIdentity(name: String, gender: String) {
        context.venomDataStore.edit { p ->
            p[Keys.BOT_NAME] = name.trim().ifBlank { "Venom" }
            p[Keys.BOT_GENDER] = gender
            p[Keys.BOT_SETUP_DONE] = true
        }
    }

    suspend fun setPermissionsOnboardingDone(done: Boolean) {
        context.venomDataStore.edit { it[Keys.PERMISSIONS_DONE] = done }
    }

    suspend fun setVenomActive(active: Boolean) {
        context.venomDataStore.edit { it[Keys.VENOM_ACTIVE] = active }
    }

    suspend fun setThemeMode(mode: String) {
        context.venomDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setGlobalLongTermMemory(enabled: Boolean) {
        context.venomDataStore.edit { it[Keys.GLOBAL_MEMORY] = enabled }
    }

    suspend fun setCallAnnouncerEnabled(enabled: Boolean) {
        context.venomDataStore.edit { it[Keys.CALL_ANNOUNCER] = enabled }
    }

    suspend fun setWhatsAppAutoReplyEnabled(enabled: Boolean) {
        context.venomDataStore.edit { it[Keys.WA_AUTO_REPLY] = enabled }
    }

    suspend fun setActiveProvider(preset: AiProviderPreset) {
        context.venomDataStore.edit { it[Keys.ACTIVE_PROVIDER] = preset.name }
    }

    suspend fun saveProviderConfig(config: ProviderConfig) {
        context.venomDataStore.edit { p ->
            p[Keys.ACTIVE_PROVIDER] = config.preset.name
            p[Keys.providerApiKey(config.preset)] = config.apiKey.trim()
            p[Keys.providerBaseUrl(config.preset)] = config.baseUrl.trim()
            p[Keys.providerModelId(config.preset)] = config.modelId.trim()
            p[Keys.providerCustomModel(config.preset)] = config.customModelName.trim()
        }
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        context.venomDataStore.edit { p ->
            p[Keys.USER_NAME] = profile.name.trim()
            p[Keys.USER_GENDER] = profile.gender
            p[Keys.USER_OCCUPATION] = profile.occupation.trim()
            p[Keys.USER_AGE] = profile.age.trim()
            p[Keys.USER_RELIGION_SEL] = profile.religionSelection
            p[Keys.USER_RELIGION_DETAILS] = if (profile.religionSelection == "Muslim") profile.religionDetails.trim() else ""
            p[Keys.USER_LANGUAGES] = profile.languages.ifEmpty { setOf("Hinglish") }.joinToString(",")
        }
    }

    suspend fun saveVoiceConfig(config: VoiceConfig) {
        context.venomDataStore.edit { p ->
            p[Keys.GEMINI_LIVE_API_KEY] = config.geminiApiKey.trim()
            p[Keys.GEMINI_LIVE_MODEL] = config.primaryModel.trim().ifBlank { "gemini-3.8-live" }
            p[Keys.GEMINI_LIVE_VOICE] = config.voiceName.ifBlank { "Aoede" }
            p[Keys.GEMINI_LIVE_CUSTOM_VOICE] = config.customVoiceModelId.trim()
            p[Keys.GEMINI_LIVE_LANGUAGES] = config.languages.ifEmpty { setOf("Hinglish") }.joinToString(",")
            p[Keys.GEMINI_LIVE_FALLBACK_MODEL] = config.fallbackModel.trim()
            p[Keys.GEMINI_LIVE_FALLBACK_VOICE] = config.fallbackVoice.trim()
        }
    }

    companion object {
        val GEMINI_LIVE_VOICES = listOf(
            "Aoede", "Puck", "Charon", "Kore", "Fenrir",
            "Leda", "Orus", "Zephyr", "Achernar", "Achird",
            "Algenib", "Algieba", "Alnilam", "Autonoe", "Callirrhoe",
            "Despina", "Enceladus", "Erinome", "Gacrux", "Iapetus",
            "Laomedeia", "Pulcherrima", "Rasalgethi", "Sadachbia", "Sadaltager",
            "Schedar", "Sulafat", "Umbriel", "Vindemiatrix", "Zubenelgenubi"
        )

        val SUPPORTED_LANGUAGES = listOf(
            "Hinglish", "English", "Hindi", "Urdu", "Arabic",
            "Bengali", "Tamil", "Telugu", "Marathi", "Spanish", "French"
        )
    }
}
