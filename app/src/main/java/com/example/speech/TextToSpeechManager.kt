package com.example.speech

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.AppLanguage
import com.example.data.CharacterVoiceConfig
import com.example.data.DeviceVoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "OmniUseTts"

class TextToSpeechManager(context: Context) {

    private data class PendingSpeechRequest(
        val messageId: String,
        val cleanText: String,
        val language: AppLanguage,
        val voiceConfig: CharacterVoiceConfig
    )

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var initialized = false
    private var pendingSpeak: PendingSpeechRequest? = null
    private var lastLocaleForVoices: AppLanguage = AppLanguage.AUTO

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    private val _statusNotice = MutableStateFlow<String?>(null)
    val statusNotice: StateFlow<String?> = _statusNotice.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<DeviceVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<DeviceVoiceOption>> = _availableVoices.asStateFlow()

    var onPlaybackCompleted: ((messageId: String) -> Unit)? = null

    private fun ensureInitialized() {
        if (tts != null) return
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                initialized = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit

                    override fun onDone(utteranceId: String?) {
                        val activeMsgId = _speakingMessageId.value
                        if (activeMsgId != null && utteranceId?.endsWith("_last") == true) {
                            _speakingMessageId.value = null
                            onPlaybackCompleted?.invoke(activeMsgId)
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _speakingMessageId.value = null
                        _statusNotice.value = "Unable to read this message aloud."
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        Log.e(TAG, "TTS error code=$errorCode for utterance=$utteranceId")
                        _speakingMessageId.value = null
                        _statusNotice.value = "Speech playback failed (code $errorCode)."
                    }

                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        if (!interrupted) {
                            val activeMsgId = _speakingMessageId.value
                            _speakingMessageId.value = null
                            if (activeMsgId != null && utteranceId?.endsWith("_last") == true) {
                                onPlaybackCompleted?.invoke(activeMsgId)
                            }
                        }
                    }
                })
                refreshAvailableVoices(lastLocaleForVoices)
                pendingSpeak?.let { req ->
                    pendingSpeak = null
                    speakInternal(req.messageId, req.cleanText, req.language, req.voiceConfig)
                }
            } else {
                initialized = false
                Log.e(TAG, "TextToSpeech initialization failed with status=$status")
                _speakingMessageId.value = null
                _statusNotice.value = "Text-to-Speech engine is unavailable on this device."
            }
        }
    }

    fun prepareVoicesForLanguage(language: AppLanguage) {
        lastLocaleForVoices = language
        if (!initialized) {
            ensureInitialized()
        } else {
            refreshAvailableVoices(language)
        }
    }

    private fun refreshAvailableVoices(language: AppLanguage) {
        val engine = tts ?: return
        val targetLocale = if (language == AppLanguage.AUTO) Locale.getDefault() else language.locale
        val targetLang = targetLocale.language
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val matching = voices
            .filter { voice ->
                voice.locale.language.equals(targetLang, ignoreCase = true)
            }
            .sortedWith(compareBy<android.speech.tts.Voice> { it.isNetworkConnectionRequired }.thenBy { it.name })
            .take(10)
            .mapIndexed { index, voice ->
                val modeTag = if (voice.isNetworkConnectionRequired) "Network" else "Local"
                val region = voice.locale.country.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                DeviceVoiceOption(
                    name = voice.name,
                    label = "Voice ${index + 1} ($modeTag$region)"
                )
            }
        _availableVoices.value = matching
    }

    fun toggleSpeak(
        messageId: String,
        rawText: String,
        language: AppLanguage,
        voiceConfig: CharacterVoiceConfig
    ) {
        if (_speakingMessageId.value == messageId) {
            stop()
            return
        }
        val cleanText = stripMarkdownForSpeech(rawText)
        if (cleanText.isBlank()) {
            _statusNotice.value = "Nothing to read aloud."
            return
        }

        lastLocaleForVoices = language
        if (!initialized) {
            _speakingMessageId.value = messageId
            pendingSpeak = PendingSpeechRequest(messageId, cleanText, language, voiceConfig)
            ensureInitialized()
            return
        }

        speakInternal(messageId, cleanText, language, voiceConfig)
    }

    fun previewVoice(
        language: AppLanguage,
        voiceConfig: CharacterVoiceConfig,
        sampleText: String
    ) {
        toggleSpeak(
            messageId = PREVIEW_MESSAGE_ID,
            rawText = sampleText,
            language = language,
            voiceConfig = voiceConfig
        )
    }

    private fun speakInternal(
        messageId: String,
        cleanText: String,
        language: AppLanguage,
        voiceConfig: CharacterVoiceConfig
    ) {
        val engine = tts ?: return
        val targetLocale = if (language == AppLanguage.AUTO) Locale.getDefault() else language.locale
        val langResult = engine.setLanguage(targetLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w(TAG, "TTS locale $targetLocale not supported ($langResult); falling back to default")
            val fallbackResult = engine.setLanguage(Locale.getDefault())
            if (fallbackResult == TextToSpeech.LANG_MISSING_DATA || fallbackResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                _speakingMessageId.value = null
                _statusNotice.value = "No TTS voice data installed for ${language.displayName}."
                return
            } else if (language != AppLanguage.AUTO) {
                _statusNotice.value = "${language.displayName} voice not installed; using device default voice."
            }
        }

        val requestedVoiceName = voiceConfig.deviceVoiceName
        if (!requestedVoiceName.isNullOrBlank()) {
            val matchedVoice = runCatching {
                engine.voices?.firstOrNull { it.name == requestedVoiceName }
            }.getOrNull()
            if (matchedVoice != null) {
                engine.voice = matchedVoice
            }
        }

        engine.setPitch(voiceConfig.effectivePitch)
        engine.setSpeechRate(voiceConfig.effectiveSpeechRate)

        engine.stop()
        _speakingMessageId.value = messageId

        val maxLen = TextToSpeech.getMaxSpeechInputLength().coerceAtLeast(1000)
        val chunks = splitIntoSpeechChunks(cleanText, maxLen - 50)
        val batchId = UUID.randomUUID().toString()

        chunks.forEachIndexed { index, chunk ->
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val suffix = if (index == chunks.lastIndex) "_last" else "_$index"
            val utteranceId = "$batchId$suffix"
            val params = Bundle()
            val result = engine.speak(chunk, queueMode, params, utteranceId)
            if (result == TextToSpeech.ERROR) {
                Log.e(TAG, "TextToSpeech.speak returned ERROR on chunk $index")
                _speakingMessageId.value = null
                _statusNotice.value = "Failed to start speech playback."
                return
            }
        }
    }

    fun stop() {
        pendingSpeak = null
        tts?.stop()
        _speakingMessageId.value = null
    }

    fun consumeStatusNotice() {
        _statusNotice.value = null
    }

    fun shutdown() {
        pendingSpeak = null
        _speakingMessageId.value = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        initialized = false
    }

    private fun stripMarkdownForSpeech(markdown: String): String {
        return markdown
            .replace(Regex("```[\\s\\S]*?```"), " Code snippet omitted. ")
            .replace(Regex("`([^`]+)`"), "$1")
            .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
            .replace(Regex("(?<![*\\w])\\*([^*\\n]+)\\*(?![*\\w])"), "$1")
            .replace(Regex("^#{1,6}\\s+", RegexOption.MULTILINE), "")
            .replace(Regex("^[•\\-*]\\s+", RegexOption.MULTILINE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun splitIntoSpeechChunks(text: String, maxChunkSize: Int): List<String> {
        if (text.length <= maxChunkSize) return listOf(text)
        val chunks = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            val end = (start + maxChunkSize).coerceAtMost(text.length)
            if (end == text.length) {
                chunks.add(text.substring(start).trim())
                break
            }
            val splitAt = text.lastIndexOfAny(charArrayOf('.', '!', '?', '\n', ' '), startIndex = end)
                .takeIf { it > start } ?: end
            chunks.add(text.substring(start, splitAt + 1).trim())
            start = splitAt + 1
        }
        return chunks.filter { it.isNotEmpty() }
    }

    companion object {
        const val PREVIEW_MESSAGE_ID = "__voice_preview__"
    }
}
