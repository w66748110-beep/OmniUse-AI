package com.example.data.local

import androidx.room.Entity
import com.example.data.CharacterVoiceConfig
import com.example.data.CharacterVoicePreset

@Entity(
    tableName = "session_voices",
    primaryKeys = ["userId", "sessionId"]
)
data class SessionVoiceEntity(
    val userId: String,
    val sessionId: String,
    val presetId: String,
    val customPitch: Float = 1.0f,
    val customSpeechRate: Float = 1.0f,
    val deviceVoiceName: String? = null
) {
    fun toDomain(): CharacterVoiceConfig = CharacterVoiceConfig(
        preset = CharacterVoicePreset.fromId(presetId),
        customPitch = customPitch,
        customSpeechRate = customSpeechRate,
        deviceVoiceName = deviceVoiceName
    )

    companion object {
        fun fromDomain(userId: String, sessionId: String, config: CharacterVoiceConfig): SessionVoiceEntity =
            SessionVoiceEntity(
                userId = userId,
                sessionId = sessionId,
                presetId = config.preset.id,
                customPitch = config.customPitch,
                customSpeechRate = config.customSpeechRate,
                deviceVoiceName = config.deviceVoiceName
            )
    }
}
