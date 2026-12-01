package com.example.ui.chat

import android.util.Log
import com.example.data.AppLanguage
import com.example.speech.SpeechToTextManager
import com.example.speech.TextToSpeechManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "VoiceTurnController"

/**
 * State-based controller managing the turn-taking lifecycle between
 * Speech-to-Text (user input) and Text-to-Speech (AI response),
 * with an interruption detection mechanism to immediately stop playback
 * if the user speaks.
 */
class VoiceTurnController(
    private val scope: CoroutineScope,
    private val sttManager: SpeechToTextManager,
    private val ttsManager: TextToSpeechManager,
    private val onSendSpokenPrompt: (prompt: String) -> Unit,
    private val onTtsSpeakRequest: (text: String) -> Unit,
    private val getLanguage: () -> AppLanguage
) {
    private val controllerJob = SupervisorJob(scope.coroutineContext[Job])
    private val controllerScope = CoroutineScope(scope.coroutineContext + controllerJob)
    private var transitionJob: Job? = null

    private val _turnState = MutableStateFlow(
        HandsFreeVoiceState(isActive = false, phase = HandsFreeVoicePhase.IDLE)
    )
    val turnState: StateFlow<HandsFreeVoiceState> = _turnState.asStateFlow()

    init {
        // Interruption callback from STT (when user speaks during TTS playback)
        sttManager.onInterruptionDetected = { partialSpeech ->
            if (_turnState.value.isActive && _turnState.value.phase == HandsFreeVoicePhase.SPEAKING) {
                Log.i(TAG, "Speech-based interruption detected during playback: $partialSpeech")
                interruptPlayback(InterruptionSource.USER_SPEECH, partialSpeech)
            }
        }

        // Silence timeout when user is in LISTENING mode
        sttManager.onSilenceTimeout = {
            if (_turnState.value.isActive && _turnState.value.phase == HandsFreeVoicePhase.LISTENING) {
                transitionJob?.cancel()
                transitionJob = controllerScope.launch {
                    delay(300L)
                    if (_turnState.value.isActive && _turnState.value.phase == HandsFreeVoicePhase.LISTENING) {
                        sttManager.startListening(getLanguage())
                    }
                }
            }
        }

        // STT partial transcript stream
        controllerScope.launch {
            sttManager.partialTranscript.collect { partial ->
                if (_turnState.value.isActive &&
                    (_turnState.value.phase == HandsFreeVoicePhase.LISTENING ||
                     _turnState.value.phase == HandsFreeVoicePhase.INTERRUPTED)
                ) {
                    _turnState.value = _turnState.value.copy(
                        phase = HandsFreeVoicePhase.LISTENING,
                        liveTranscript = partial
                    )
                }
            }
        }

        // STT final transcript
        controllerScope.launch {
            sttManager.finalTranscript.collect { final ->
                if (!final.isNullOrBlank() && _turnState.value.isActive &&
                    (_turnState.value.phase == HandsFreeVoicePhase.LISTENING ||
                     _turnState.value.phase == HandsFreeVoicePhase.INTERRUPTED)
                ) {
                    onUserTurnCompleted(final)
                    sttManager.consumeFinalTranscript()
                }
            }
        }

        // TTS completion callback
        ttsManager.onPlaybackCompleted = { messageId ->
            if (messageId == ChatViewModel.HANDS_FREE_TTS_ID &&
                _turnState.value.isActive &&
                _turnState.value.phase == HandsFreeVoicePhase.SPEAKING
            ) {
                onAiPlaybackCompleted()
            }
        }
    }

    fun startSession(): Boolean {
        if (!sttManager.hasAudioPermission()) {
            return false
        }
        transitionJob?.cancel()
        ttsManager.stop()
        sttManager.isInterruptionDetectionArmed = false
        _turnState.value = HandsFreeVoiceState(
            isActive = true,
            phase = HandsFreeVoicePhase.LISTENING,
            liveTranscript = "",
            latestAiResponse = "",
            wasInterrupted = false,
            interruptionSource = null
        )
        return sttManager.startListening(getLanguage())
    }

    fun stopSession() {
        transitionJob?.cancel()
        sttManager.isInterruptionDetectionArmed = false
        _turnState.value = HandsFreeVoiceState(isActive = false, phase = HandsFreeVoicePhase.IDLE)
        sttManager.stopListening()
        ttsManager.stop()
    }

    fun shutdown() {
        stopSession()
        controllerJob.cancel()
    }

    fun interruptPlayback(source: InterruptionSource, primedTranscript: String = "") {
        if (!_turnState.value.isActive) return
        transitionJob?.cancel()
        sttManager.isInterruptionDetectionArmed = false
        ttsManager.stop()

        val count = _turnState.value.interruptionCount + 1
        _turnState.value = _turnState.value.copy(
            phase = HandsFreeVoicePhase.INTERRUPTED,
            liveTranscript = primedTranscript,
            wasInterrupted = true,
            interruptionSource = source,
            interruptionCount = count
        )

        transitionJob = controllerScope.launch {
            delay(150L)
            if (_turnState.value.isActive && _turnState.value.phase == HandsFreeVoicePhase.INTERRUPTED) {
                _turnState.value = _turnState.value.copy(
                    phase = HandsFreeVoicePhase.LISTENING,
                    liveTranscript = primedTranscript
                )
                sttManager.startListening(getLanguage())
            }
        }
    }

    fun togglePause() {
        if (!_turnState.value.isActive) return
        transitionJob?.cancel()
        val current = _turnState.value.phase
        if (current == HandsFreeVoicePhase.PAUSED) {
            _turnState.value = _turnState.value.copy(
                phase = HandsFreeVoicePhase.LISTENING,
                liveTranscript = ""
            )
            sttManager.startListening(getLanguage())
        } else {
            sttManager.isInterruptionDetectionArmed = false
            ttsManager.stop()
            sttManager.stopListening()
            _turnState.value = _turnState.value.copy(phase = HandsFreeVoicePhase.PAUSED)
        }
    }

    private fun onUserTurnCompleted(spokenPrompt: String) {
        val clean = spokenPrompt.trim()
        if (clean.isBlank() || !_turnState.value.isActive) return

        transitionJob?.cancel()
        sttManager.isInterruptionDetectionArmed = false
        _turnState.value = _turnState.value.copy(
            phase = HandsFreeVoicePhase.THINKING,
            liveTranscript = clean,
            wasInterrupted = false,
            interruptionSource = null
        )
        onSendSpokenPrompt(clean)
    }

    fun onAiResponseGenerated(responseReply: String) {
        if (!_turnState.value.isActive || _turnState.value.phase == HandsFreeVoicePhase.PAUSED) return

        transitionJob?.cancel()
        _turnState.value = _turnState.value.copy(
            phase = HandsFreeVoicePhase.SPEAKING,
            latestAiResponse = responseReply,
            wasInterrupted = false,
            interruptionSource = null
        )

        // Arm interruption detection so if user speaks, playback stops immediately
        sttManager.isInterruptionDetectionArmed = true
        // Keep recognizer active to detect user barge-in speech
        sttManager.startListening(getLanguage())

        onTtsSpeakRequest(responseReply)
    }

    fun onAiGenerationFailed(errorMessage: String) {
        if (!_turnState.value.isActive) return
        transitionJob?.cancel()
        sttManager.isInterruptionDetectionArmed = false
        _turnState.value = _turnState.value.copy(
            phase = HandsFreeVoicePhase.LISTENING,
            errorMessage = errorMessage
        )
        transitionJob = controllerScope.launch {
            delay(1000L)
            if (_turnState.value.isActive && _turnState.value.phase == HandsFreeVoicePhase.LISTENING) {
                sttManager.startListening(getLanguage())
            }
        }
    }

    private fun onAiPlaybackCompleted() {
        if (!_turnState.value.isActive || _turnState.value.phase == HandsFreeVoicePhase.PAUSED) return
        sttManager.isInterruptionDetectionArmed = false
        transitionJob?.cancel()
        transitionJob = controllerScope.launch {
            delay(250L) // Brief organic pause before listening for next user turn
            if (_turnState.value.isActive && _turnState.value.phase != HandsFreeVoicePhase.PAUSED) {
                _turnState.value = _turnState.value.copy(
                    phase = HandsFreeVoicePhase.LISTENING,
                    liveTranscript = ""
                )
                sttManager.startListening(getLanguage())
            }
        }
    }

    fun updateStreamingPartial(partialText: String) {
        if (_turnState.value.isActive) {
            _turnState.value = _turnState.value.copy(latestAiResponse = partialText)
        }
    }
}
