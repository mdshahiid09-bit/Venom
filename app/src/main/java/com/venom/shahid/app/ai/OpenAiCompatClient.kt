package com.venom.shahid.app.ai

import com.venom.shahid.app.data.prefs.ProviderConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ChatTurn(
    val role: String,
    val text: String,
    val base64Image: String? = null
)

class OpenAiCompatClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun normalizedBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        return trimmed
    }

    suspend fun fetchModels(config: ProviderConfig): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.apiKey.isNotBlank()) { "Please enter an API key first." }
            require(config.baseUrl.isNotBlank()) { "Please enter a valid Base URL." }
            val url = "${normalizedBaseUrl(config.baseUrl)}/models"
            val req = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer ${config.apiKey.trim()}")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("HTTP ${resp.code}: ${extractErrorMessage(body)}")
                }
                val root = JSONObject(body)
                val data = root.optJSONArray("data") ?: JSONArray()
                val models = mutableListOf<String>()
                for (i in 0 until data.length()) {
                    val id = data.optJSONObject(i)?.optString("id").orEmpty()
                    if (id.isNotBlank()) models.add(id)
                }
                models.sorted()
            }
        }
    }

    suspend fun sendChatCompletion(
        config: ProviderConfig,
        systemPrompt: String,
        turns: List<ChatTurn>
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.apiKey.isNotBlank()) { "Configure your AI provider API key in Chat Settings first." }
            require(config.baseUrl.isNotBlank()) { "Configure a valid Base URL in Chat Settings." }
            val model = config.effectiveModel
            require(model.isNotBlank()) { "Select or enter a Model ID in Chat Settings." }

            val messages = JSONArray()
            if (systemPrompt.isNotBlank()) {
                messages.put(JSONObject().apply {
                    put("role", "system")
                    put("content", systemPrompt)
                })
            }
            for (turn in turns) {
                if (turn.base64Image != null) {
                    val parts = JSONArray().apply {
                        put(JSONObject().apply {
                            put("type", "text")
                            put("text", turn.text.ifBlank { "Analyze this image in detail." })
                        })
                        put(JSONObject().apply {
                            put("type", "image_url")
                            put("image_url", JSONObject().apply {
                                put("url", "data:image/jpeg;base64,${turn.base64Image}")
                            })
                        })
                    }
                    messages.put(JSONObject().apply {
                        put("role", turn.role)
                        put("content", parts)
                    })
                } else {
                    messages.put(JSONObject().apply {
                        put("role", turn.role)
                        put("content", turn.text)
                    })
                }
            }

            val payload = JSONObject().apply {
                put("model", model)
                put("messages", messages)
                put("temperature", 0.7)
            }

            val url = "${normalizedBaseUrl(config.baseUrl)}/chat/completions"
            val req = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer ${config.apiKey.trim()}")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("HTTP ${resp.code}: ${extractErrorMessage(body)}")
                }
                val root = JSONObject(body)
                val choices = root.optJSONArray("choices")
                val first = choices?.optJSONObject(0)
                val msg = first?.optJSONObject("message")
                val content = msg?.optString("content").orEmpty().trim()
                if (content.isBlank()) throw IllegalStateException("Provider returned an empty reply.")
                content
            }
        }
    }

    suspend fun generateImage(
        config: ProviderConfig,
        prompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.apiKey.isNotBlank()) { "Configure your AI provider API key first." }
            require(config.baseUrl.isNotBlank()) { "Configure a valid Base URL first." }
            val model = config.effectiveModel.ifBlank { "gpt-image-1" }

            val payload = JSONObject().apply {
                put("model", model)
                put("prompt", prompt)
                put("n", 1)
                put("size", "1024x1024")
            }

            val url = "${normalizedBaseUrl(config.baseUrl)}/images/generations"
            val req = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer ${config.apiKey.trim()}")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("HTTP ${resp.code}: ${extractErrorMessage(body)}")
                }
                val root = JSONObject(body)
                val data = root.optJSONArray("data")?.optJSONObject(0)
                    ?: throw IllegalStateException("No image data returned by provider.")
                val imageUrl = data.optString("url")
                val b64 = data.optString("b64_json")
                when {
                    imageUrl.isNotBlank() -> imageUrl
                    b64.isNotBlank() -> "data:image/png;base64,$b64"
                    else -> throw IllegalStateException("Provider response contained neither image URL nor base64 data.")
                }
            }
        }
    }

    private fun extractErrorMessage(body: String): String {
        return runCatching {
            val obj = JSONObject(body)
            obj.optJSONObject("error")?.optString("message")
                ?.takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
                ?: body.take(200)
        }.getOrDefault(body.take(200))
    }
}
