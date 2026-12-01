package com.example.data

enum class CharacterVoicePreset(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val pitch: Float,
    val speechRate: Float
) {
    NATURAL(
        id = "natural",
        displayName = "Natural",
        subtitle = "Balanced everyday tone",
        pitch = 1.0f,
        speechRate = 1.0f
    ),
    YOUNGER_BRIGHT(
        id = "younger_bright",
        displayName = "Younger",
        subtitle = "Higher, brighter pitch that sounds younger",
        pitch = 1.38f,
        speechRate = 1.08f
    ),
    YOUTHFUL_UPBEAT(
        id = "youthful_upbeat",
        displayName = "Youthful & Upbeat",
        subtitle = "Lively, energetic, faster cadence",
        pitch = 1.24f,
        speechRate = 1.18f
    ),
    WARM_GENTLE(
        id = "warm_gentle",
        displayName = "Warm & Gentle",
        subtitle = "Soft, approachable, unhurried delivery",
        pitch = 1.08f,
        speechRate = 0.92f
    ),
    CALM_MENTOR(
        id = "calm_mentor",
        displayName = "Calm & Steady",
        subtitle = "Grounded, composed, thoughtful pace",
        pitch = 0.86f,
        speechRate = 0.90f
    ),
    DEEP_MATURE(
        id = "deep_mature",
        displayName = "Deep & Older",
        subtitle = "Lower, resonant, mature authority",
        pitch = 0.72f,
        speechRate = 0.93f
    ),
    CUSTOM(
        id = "custom",
        displayName = "Custom",
        subtitle = "Fine-tune pitch and speaking speed",
        pitch = 1.0f,
        speechRate = 1.0f
    );

    companion object {
        fun fromId(id: String?): CharacterVoicePreset =
            entries.firstOrNull { it.id == id } ?: NATURAL
    }
}

data class CharacterVoiceConfig(
    val preset: CharacterVoicePreset = CharacterVoicePreset.NATURAL,
    val customPitch: Float = 1.0f,
    val customSpeechRate: Float = 1.0f,
    val deviceVoiceName: String? = null
) {
    val effectivePitch: Float
        get() = (if (preset == CharacterVoicePreset.CUSTOM) customPitch else preset.pitch)
            .coerceIn(MIN_PITCH, MAX_PITCH)

    val effectiveSpeechRate: Float
        get() = (if (preset == CharacterVoicePreset.CUSTOM) customSpeechRate else preset.speechRate)
            .coerceIn(MIN_SPEED, MAX_SPEED)

    companion object {
        const val MIN_PITCH = 0.55f
        const val MAX_PITCH = 1.75f
        const val MIN_SPEED = 0.65f
        const val MAX_SPEED = 1.55f
    }
}

data class DeviceVoiceOption(
    val name: String,
    val label: String
)
