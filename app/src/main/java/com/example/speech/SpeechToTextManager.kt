package com.example.speech

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "OmniUseStt"

class SpeechToTextManager(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _finalTranscript = MutableStateFlow<String?>(null)
    val finalTranscript: StateFlow<String?> = _finalTranscript.asStateFlow()

    private val _statusNotice = MutableStateFlow<String?>(null)
    val statusNotice: StateFlow<String?> = _statusNotice.asStateFlow()

    private val _audioRmsDb = MutableStateFlow(0f)
    val audioRmsDb: StateFlow<Float> = _audioRmsDb.asStateFlow()

    var isInterruptionDetectionArmed: Boolean = false
    var onInterruptionDetected: ((partialText: String) -> Unit)? = null
    var onSpeechStarted: (() -> Unit)? = null
    var onSilenceTimeout: (() -> Unit)? = null

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    fun isRecognitionAvailable(): Boolean =
        runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }.getOrDefault(false)

    fun buildFallbackRecognizerIntent(language: AppLanguage): Intent {
        val localeTag = resolveLocaleTag(language)
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your message…")
        }
    }

    fun startListening(language: AppLanguage): Boolean {
        if (!hasAudioPermission()) {
            _statusNotice.value = "Microphone permission is required for voice dictation."
            return false
        }
        if (!isRecognitionAvailable()) {
            return false
        }

        mainHandler.post {
            try {
                recognizer?.destroy()
                val instance = SpeechRecognizer.createSpeechRecognizer(appContext)
                recognizer = instance

                instance.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        _partialTranscript.value = ""
                    }

                    override fun onBeginningOfSpeech() {
                        onSpeechStarted?.invoke()
                        if (isInterruptionDetectionArmed) {
                            onInterruptionDetected?.invoke(_partialTranscript.value)
                        }
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val cleanDb = rmsdB.coerceAtLeast(0f)
                        _audioRmsDb.value = cleanDb
                        if (isInterruptionDetectionArmed && cleanDb >= 7.0f) {
                            onInterruptionDetected?.invoke(_partialTranscript.value)
                        }
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _audioRmsDb.value = 0f
                    }

                    override fun onError(error: Int) {
                        Log.w(TAG, "SpeechRecognizer error code=$error")
                        _isListening.value = false
                        _partialTranscript.value = ""
                        _audioRmsDb.value = 0f
                        if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                            onSilenceTimeout?.invoke()
                        }
                        _statusNotice.value = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                "Didn't catch any speech. Tap the mic to try again."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                "Microphone permission is required for dictation."
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Speech recognition network error. Check your connection."
                            SpeechRecognizer.ERROR_AUDIO ->
                                "Unable to capture audio from the microphone."
                            else ->
                                "Speech recognition unavailable right now."
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _audioRmsDb.value = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()?.trim().orEmpty()
                        _partialTranscript.value = ""
                        if (text.isNotEmpty()) {
                            _finalTranscript.value = text
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()?.trim().orEmpty()
                        if (text.isNotEmpty()) {
                            _partialTranscript.value = text
                            if (isInterruptionDetectionArmed) {
                                onInterruptionDetected?.invoke(text)
                            }
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, resolveLocaleTag(language))
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }

                _isListening.value = true
                instance.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                _isListening.value = false
                _statusNotice.value = "Unable to start speech recognition."
            }
        }
        return true
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { recognizer?.stopListening() }
            _isListening.value = false
        }
    }

    fun consumeFinalTranscript() {
        _finalTranscript.value = null
    }

    fun consumeStatusNotice() {
        _statusNotice.value = null
    }

    fun shutdown() {
        mainHandler.post {
            runCatching {
                recognizer?.cancel()
                recognizer?.destroy()
            }
            recognizer = null
            _isListening.value = false
            _partialTranscript.value = ""
        }
    }

    private fun resolveLocaleTag(language: AppLanguage): String {
        val locale = if (language == AppLanguage.AUTO) Locale.getDefault() else language.locale
        return locale.toLanguageTag()
    }
}
