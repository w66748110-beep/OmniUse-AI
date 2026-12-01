package com.example.ui.chat

enum class HandsFreeVoicePhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    INTERRUPTED,
    PAUSED
}

enum class InterruptionSource {
    USER_SPEECH,
    USER_TAP,
    MANUAL_STOP
}

data class HandsFreeVoiceState(
    val isActive: Boolean = false,
    val phase: HandsFreeVoicePhase = HandsFreeVoicePhase.IDLE,
    val liveTranscript: String = "",
    val latestAiResponse: String = "",
    val wasInterrupted: Boolean = false,
    val interruptionSource: InterruptionSource? = null,
    val interruptionCount: Int = 0,
    val isMicMuted: Boolean = false,
    val errorMessage: String? = null
)
