package com.venom.shahid.app.ai

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Base64
import com.venom.shahid.app.data.prefs.VoiceConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

enum class LiveVoiceStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    PAUSED_FOR_CALL,
    ERROR
}

data class LiveVoiceState(
    val status: LiveVoiceStatus = LiveVoiceStatus.DISCONNECTED,
    val isMicActive: Boolean = false,
    val activeModel: String = "",
    val activeVoice: String = "",
    val statusMessage: String = "Voice session inactive",
    val transcriptLines: List<String> = emptyList()
)

class GeminiLiveClient {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow(LiveVoiceState())
    val state: StateFlow<LiveVoiceState> = _state.asStateFlow()

    @Volatile private var webSocket: WebSocket? = null
    @Volatile private var audioRecord: AudioRecord? = null
    @Volatile private var audioTrack: AudioTrack? = null
    @Volatile private var micJob: Job? = null
    @Volatile private var isPausedForCall = false
    @Volatile private var isFallbackAttempted = false
    @Volatile private var currentConfig: VoiceConfig? = null
    @Volatile private var currentSystemPrompt: String = ""

    fun connect(config: VoiceConfig, systemPrompt: String, useFallback: Boolean = false) {
        if (config.geminiApiKey.isBlank()) {
            _state.value = _state.value.copy(
                status = LiveVoiceStatus.ERROR,
                statusMessage = "Please enter your Gemini API key and save configuration."
            )
            return
        }
        disconnectInternal(resetFallback = !useFallback)
        currentConfig = config
        currentSystemPrompt = systemPrompt

        val modelToUse = if (useFallback && config.fallbackModel.isNotBlank()) {
            config.fallbackModel.trim()
        } else {
            config.primaryModel.trim().ifBlank { "gemini-3.8-live" }
        }
        val voiceToUse = when {
            useFallback && config.fallbackVoice.isNotBlank() -> config.fallbackVoice.trim()
            config.customVoiceModelId.isNotBlank() -> config.customVoiceModelId.trim()
            else -> config.voiceName.ifBlank { "Aoede" }
        }

        _state.value = _state.value.copy(
            status = LiveVoiceStatus.CONNECTING,
            activeModel = modelToUse,
            activeVoice = voiceToUse,
            statusMessage = if (useFallback) "Connecting to fallback ($modelToUse)..." else "Connecting to $modelToUse..."
        )

        val wsUrl = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=${config.geminiApiKey.trim()}"
        val request = Request.Builder().url(wsUrl).build()

        webSocket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                sendSetupMessage(ws, modelToUse, voiceToUse, systemPrompt)
            }

            override fun onMessage(ws: WebSocket, text: String) {
                handleServerMessage(text)
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                val cfg = currentConfig
                if (!isFallbackAttempted && cfg != null && cfg.fallbackModel.isNotBlank()) {
                    isFallbackAttempted = true
                    connect(cfg, currentSystemPrompt, useFallback = true)
                } else {
                    _state.value = _state.value.copy(
                        status = LiveVoiceStatus.ERROR,
                        isMicActive = false,
                        statusMessage = "Live connection failed: ${t.message ?: response?.message ?: "Unknown error"}"
                    )
                    stopAudioHardware()
                }
            }

            override fun onClosing(ws: WebSocket, code: Int, reason: String) {
                ws.close(1000, null)
                if (_state.value.status != LiveVoiceStatus.ERROR) {
                    _state.value = _state.value.copy(
                        status = LiveVoiceStatus.DISCONNECTED,
                        isMicActive = false,
                        statusMessage = if (reason.isNotBlank()) "Closed: $reason" else "Voice session ended"
                    )
                }
                stopAudioHardware()
            }
        })
    }

    private fun sendSetupMessage(ws: WebSocket, model: String, voice: String, systemPrompt: String) {
        val modelPath = if (model.startsWith("models/")) model else "models/$model"
        val setup = JSONObject().apply {
            put("setup", JSONObject().apply {
                put("model", modelPath)
                put("generationConfig", JSONObject().apply {
                    put("responseModalities", JSONArray().put("AUDIO"))
                    put("speechConfig", JSONObject().apply {
                        put("voiceConfig", JSONObject().apply {
                            put("prebuiltVoiceConfig", JSONObject().apply {
                                put("voiceName", voice)
                            })
                        })
                    })
                })
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().apply {
                        put("text", systemPrompt)
                    }))
                })
                put("outputAudioTranscription", JSONObject())
                put("inputAudioTranscription", JSONObject())
            })
        }
        ws.send(setup.toString())
    }

    private fun handleServerMessage(text: String) {
        runCatching {
            val json = JSONObject(text)
            if (json.has("setupComplete")) {
                initAudioTrack()
                _state.value = _state.value.copy(
                    status = if (isPausedForCall) LiveVoiceStatus.PAUSED_FOR_CALL else LiveVoiceStatus.CONNECTED,
                    statusMessage = if (isPausedForCall) "Paused during active phone call" else "Connected (${_state.value.activeModel} • ${_state.value.activeVoice})"
                )
                if (!isPausedForCall) {
                    startMicCapture()
                }
                return
            }

            val serverContent = json.optJSONObject("serverContent") ?: return
            if (serverContent.optBoolean("interrupted", false)) {
                flushAudioTrack()
            }

            val inputTranscript = serverContent.optJSONObject("inputTranscription")?.optString("text").orEmpty()
            if (inputTranscript.isNotBlank()) {
                appendTranscript("You: $inputTranscript")
            }

            val outputTranscript = serverContent.optJSONObject("outputTranscription")?.optString("text").orEmpty()
            if (outputTranscript.isNotBlank()) {
                appendTranscript("Venom: $outputTranscript")
            }

            val modelTurn = serverContent.optJSONObject("modelTurn") ?: return
            val parts = modelTurn.optJSONArray("parts") ?: return
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                val inlineData = part.optJSONObject("inlineData") ?: continue
                val mimeType = inlineData.optString("mimeType")
                val data = inlineData.optString("data")
                if (mimeType.startsWith("audio/pcm") && data.isNotBlank() && !isPausedForCall) {
                    val pcmBytes = Base64.decode(data, Base64.DEFAULT)
                    audioTrack?.write(pcmBytes, 0, pcmBytes.size)
                }
            }
        }
    }

    private fun appendTranscript(line: String) {
        val current = _state.value.transcriptLines
        val updated = (current + line).takeLast(30)
        _state.value = _state.value.copy(transcriptLines = updated)
    }

    @SuppressLint("MissingPermission")
    fun startMicCapture() {
        if (isPausedForCall || webSocket == null) return
        if (micJob?.isActive == true) return

        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(3200)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        }.getOrNull() ?: return

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return
        }

        audioRecord = recorder
        recorder.startRecording()
        _state.value = _state.value.copy(isMicActive = true)

        micJob = scope.launch {
            val buffer = ByteArray(1280) // ~40ms at 16kHz 16-bit mono
            while (isActive && !isPausedForCall && webSocket != null) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    val encoded = Base64.encodeToString(buffer, 0, read, Base64.NO_WRAP)
                    val msg = JSONObject().apply {
                        put("realtimeInput", JSONObject().apply {
                            put("mediaChunks", JSONArray().put(JSONObject().apply {
                                put("mimeType", "audio/pcm;rate=16000")
                                put("data", encoded)
                            }))
                        })
                    }
                    webSocket?.send(msg.toString())
                }
            }
        }
    }

    fun stopMicCapture() {
        micJob?.cancel()
        micJob = null
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
        _state.value = _state.value.copy(isMicActive = false)
    }

    fun setPausedForPhoneCall(paused: Boolean) {
        isPausedForCall = paused
        if (paused) {
            stopMicCapture()
            flushAudioTrack()
            if (webSocket != null) {
                _state.value = _state.value.copy(
                    status = LiveVoiceStatus.PAUSED_FOR_CALL,
                    statusMessage = "AI audio & mic paused during phone call"
                )
            }
        } else {
            if (webSocket != null && _state.value.status == LiveVoiceStatus.PAUSED_FOR_CALL) {
                _state.value = _state.value.copy(
                    status = LiveVoiceStatus.CONNECTED,
                    statusMessage = "Resumed (${_state.value.activeModel})"
                )
                startMicCapture()
            }
        }
    }

    private fun initAudioTrack() {
        val sampleRate = 24000
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4800)

        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build().apply { play() }
    }

    private fun flushAudioTrack() {
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            if (!isPausedForCall) audioTrack?.play()
        }
    }

    private fun stopAudioHardware() {
        stopMicCapture()
        runCatching {
            audioTrack?.stop()
            audioTrack?.release()
        }
        audioTrack = null
    }

    fun disconnect() {
        disconnectInternal(resetFallback = true)
        _state.value = _state.value.copy(
            status = LiveVoiceStatus.DISCONNECTED,
            isMicActive = false,
            statusMessage = "Voice session inactive"
        )
    }

    private fun disconnectInternal(resetFallback: Boolean) {
        if (resetFallback) isFallbackAttempted = false
        stopAudioHardware()
        runCatching { webSocket?.close(1000, "User ended session") }
        webSocket = null
    }
}
