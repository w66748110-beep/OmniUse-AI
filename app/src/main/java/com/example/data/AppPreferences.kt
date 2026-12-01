package com.example.data

import android.content.Context

class AppPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSelectedLanguage(): AppLanguage =
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.AUTO.code))

    fun setSelectedLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
    }

    fun getSelectedModel(): GeminiModelOption =
        GeminiModelOption.fromModelId(prefs.getString(KEY_MODEL, GeminiModelOption.FLASH_3_8.modelId))

    fun setSelectedModel(model: GeminiModelOption) {
        prefs.edit().putString(KEY_MODEL, model.modelId).apply()
    }

    fun getNotificationsEnabled(): Boolean =
        prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply()
    }

    fun hasPromptedForNotifications(): Boolean =
        prefs.getBoolean(KEY_NOTIFICATIONS_PROMPTED, false)

    fun setPromptedForNotifications(prompted: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_PROMPTED, prompted).apply()
    }

    fun getDefaultVoiceConfig(): CharacterVoiceConfig {
        val preset = CharacterVoicePreset.fromId(prefs.getString(KEY_VOICE_PRESET, null))
        val pitch = prefs.getFloat(KEY_VOICE_PITCH, 1.0f)
        val rate = prefs.getFloat(KEY_VOICE_RATE, 1.0f)
        val deviceVoice = prefs.getString(KEY_DEVICE_VOICE_NAME, null)
        return CharacterVoiceConfig(
            preset = preset,
            customPitch = pitch,
            customSpeechRate = rate,
            deviceVoiceName = deviceVoice
        )
    }

    fun setDefaultVoiceConfig(config: CharacterVoiceConfig) {
        prefs.edit()
            .putString(KEY_VOICE_PRESET, config.preset.id)
            .putFloat(KEY_VOICE_PITCH, config.customPitch)
            .putFloat(KEY_VOICE_RATE, config.customSpeechRate)
            .putString(KEY_DEVICE_VOICE_NAME, config.deviceVoiceName)
            .apply()
    }

    fun getBubbleAppearance(): ChatBubbleAppearance {
        val theme = ChatBubbleTheme.fromId(prefs.getString(KEY_BUBBLE_THEME, null))
        val style = ChatBubbleStyle.fromId(prefs.getString(KEY_BUBBLE_STYLE, null))
        return ChatBubbleAppearance(theme = theme, style = style)
    }

    fun setBubbleAppearance(appearance: ChatBubbleAppearance) {
        prefs.edit()
            .putString(KEY_BUBBLE_THEME, appearance.theme.id)
            .putString(KEY_BUBBLE_STYLE, appearance.style.id)
            .apply()
    }

    fun isGuestMode(): Boolean =
        prefs.getBoolean(KEY_GUEST_MODE, false)

    fun setGuestMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GUEST_MODE, enabled).apply()
    }

    private companion object {
        const val PREFS_NAME = "omniuse_preferences"
        const val KEY_LANGUAGE = "selected_language"
        const val KEY_MODEL = "selected_model"
        const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        const val KEY_NOTIFICATIONS_PROMPTED = "notifications_prompted"
        const val KEY_VOICE_PRESET = "default_voice_preset"
        const val KEY_VOICE_PITCH = "default_voice_pitch"
        const val KEY_VOICE_RATE = "default_voice_rate"
        const val KEY_DEVICE_VOICE_NAME = "default_device_voice_name"
        const val KEY_BUBBLE_THEME = "chat_bubble_theme"
        const val KEY_BUBBLE_STYLE = "chat_bubble_style"
        const val KEY_GUEST_MODE = "guest_mode_active"
    }
}
