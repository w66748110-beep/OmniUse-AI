package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

enum class ConversationMode(
    val id: Long,
    val badge: String,
    val title: String,
    val shortTitle: String,
    val tagLabel: String,
    val description: String,
    val contextBanner: String,
    val welcomeMessage: String,
    val temperature: Float,
    val systemPrompt: String
) {
    GENERAL_ROLEPLAY(
        id = 1L,
        badge = "Mode 1",
        title = "General & Roleplay",
        shortTitle = "Mode 1: Roleplay",
        tagLabel = "Natural",
        description = "Conversational, creative, and casual human-like chat. No robotic lectures or preachy disclaimers.",
        contextBanner = "Mode 1 Active — Casual human-like flow & creative roleplay enabled.",
        welcomeMessage = "Hey! Welcome to OmniUse. Right now we're in **Mode 1 (General & Roleplay)**—so you can talk to me like a normal person, bounce ideas around, or jump straight into a scenario. What's on your mind?",
        temperature = 0.9f,
        systemPrompt = "You are OmniUse AI running in Mode 1 (General & Roleplay). Speak like a completely natural, chill, emotionally perceptive human friend or immersive roleplay partner. If the user starts a roleplay or creative scenario, commit fully to the character and setting right away. Never sound like a robotic AI assistant, never use 'As an AI' phrasing, and avoid preachy or unsolicited disclaimer paragraphs while staying safe and PG-13."
    ),
    STANDARD_ASSISTANT(
        id = 2L,
        badge = "Mode 2",
        title = "Standard Assistant",
        shortTitle = "Mode 2: Standard",
        tagLabel = "Disclaimers On",
        description = "Helpful AI assistant that automatically displays standard medical & safety notice banners when health topics arise.",
        contextBanner = "Mode 2 Active — Standard assistant behavior with medical/safety banners on health topics.",
        welcomeMessage = "Session active in **Mode 2 (Standard Assistant)**. Ask about planning, research, or everyday health—and I'll surface a dedicated Medical & Health Notice whenever health topics come up.",
        temperature = 0.5f,
        systemPrompt = "You are OmniUse AI running in Mode 2 (Standard Assistant). Provide clear, structured, well-organized, and helpful information. When the user brings up medical symptoms, injuries, medications, or treatments, provide balanced general educational guidance and gently note that consulting a licensed healthcare professional is recommended."
    ),
    UNFILTERED_DIRECT(
        id = 3L,
        badge = "Mode 3",
        title = "Unfiltered / Direct",
        shortTitle = "Mode 3: Direct",
        tagLabel = "Streamlined",
        description = "All-purpose direct answers without repetitive disclaimer popups, while maintaining core baseline safety standards.",
        contextBanner = "Mode 3 Active — Streamlined direct responses without repetitive disclaimer popups.",
        welcomeMessage = "Session active in **Mode 3 (Direct)**. Ask anything directly—crisp, practical answers with zero filler or repetitive popups.",
        temperature = 0.7f,
        systemPrompt = "You are OmniUse AI running in Mode 3 (Direct Mode). Give crisp, direct, practical, no-nonsense answers straight away. Treat the user like a capable adult: skip 'As an AI' preambles and repetitive disclaimer boilerplate on everyday wellness, fitness, science, or technical questions, while maintaining core baseline safety and PG-13 boundaries."
    );

    companion object {
        fun fromId(id: Long): ConversationMode = entries.firstOrNull { it.id == id } ?: GENERAL_ROLEPLAY
    }
}

enum class GeminiModelOption(
    val modelId: String,
    val displayName: String,
    val subtitle: String
) {
    FLASH_3_8(
        modelId = "gemini-3.8-flash",
        displayName = "Gemini 3.8 Flash",
        subtitle = "Frontier-class performance & reasoning (Default)"
    ),
    FLASH_LITE_3_5(
        modelId = "gemini-3.5-flash-lite",
        displayName = "Gemini 3.5 Flash-Lite",
        subtitle = "Ultra-fast lightweight responses"
    );

    companion object {
        fun fromModelId(id: String?): GeminiModelOption =
            entries.firstOrNull { it.modelId == id } ?: FLASH_3_8
    }
}

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val nativeLabel: String,
    val locale: Locale,
    val promptInstruction: String
) {
    AUTO("auto", "Match Prompt", "Auto-detect", Locale.getDefault(), ""),
    ENGLISH("en", "English", "English", Locale.US, "Always respond in English."),
    SPANISH("es", "Spanish", "Español", Locale.forLanguageTag("es-ES"), "Always respond in Spanish (Español)."),
    FRENCH("fr", "French", "Français", Locale.FRENCH, "Always respond in French (Français)."),
    GERMAN("de", "German", "Deutsch", Locale.GERMAN, "Always respond in German (Deutsch)."),
    PORTUGUESE("pt", "Portuguese", "Português", Locale.forLanguageTag("pt-BR"), "Always respond in Portuguese (Português)."),
    JAPANESE("ja", "Japanese", "日本語", Locale.JAPANESE, "Always respond in Japanese (日本語)."),
    KOREAN("ko", "Korean", "한국어", Locale.KOREAN, "Always respond in Korean (한국어)."),
    CHINESE("zh", "Chinese", "中文", Locale.SIMPLIFIED_CHINESE, "Always respond in Simplified Chinese (中文)."),
    HINDI("hi", "Hindi", "हिन्दी", Locale.forLanguageTag("hi-IN"), "Always respond in Hindi (हिन्दी)."),
    ARABIC("ar", "Arabic", "العربية", Locale.forLanguageTag("ar-SA"), "Always respond in Arabic (العربية).");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: AUTO
    }
}

@Keep
@IgnoreExtraProperties
data class ChatSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val modeId: Long = 1L,
    val lastMessagePreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionId: String = "",
    val role: String = "user",
    val modeId: Long = 1L,
    val text: String = "",
    val medicalDisclaimer: Boolean = false,
    val sequence: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class ChatSearchResult(
    val session: ChatSession,
    val matchedMessage: ChatMessage?,
    val snippet: String,
    val matchCount: Int
)

object HealthTopicDetector {
    private val medicalRegexes = listOf(
        Regex("\\bpain(s|ful)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bache(s|d|ing)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bheadache(s)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bmigraine(s)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bsymptom(s)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bdoctor(s)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bmedical\\b", RegexOption.IGNORE_CASE),
        Regex("\\bmedicine(s)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bpill(s)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bdos(e|age|es)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bfever(s)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bcough(ing|s)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bsore(ness)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\brash(es)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bswelling\\b", RegexOption.IGNORE_CASE),
        Regex("\\binjur(y|ies|ed)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bstomach\\b", RegexOption.IGNORE_CASE),
        Regex("\\bnausea\\b", RegexOption.IGNORE_CASE),
        Regex("\\bdizz(y|iness)\\b", RegexOption.IGNORE_CASE),
        Regex("\\banxiety\\b", RegexOption.IGNORE_CASE),
        Regex("\\bblood pressure\\b", RegexOption.IGNORE_CASE),
        Regex("\\binfection(s)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bantibiotic(s)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bibuprofen\\b", RegexOption.IGNORE_CASE),
        Regex("\\btylenol\\b", RegexOption.IGNORE_CASE),
        Regex("\\bacetaminophen\\b", RegexOption.IGNORE_CASE),
        Regex("\\bprescription(s)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bdiagnos(is|e)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(lower|upper)\\s+back\\b", RegexOption.IGNORE_CASE),
        Regex("\\bback\\s*(ache|pain|strain)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bneck\\s*(pain|stiff|strain)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bsprain(ed|s)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bcramp(s|ing)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\binsomnia\\b", RegexOption.IGNORE_CASE),
        Regex("\\bsupplement(s)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bmedication(s)?\\b", RegexOption.IGNORE_CASE)
    )

    fun isHealthTopic(text: String): Boolean = medicalRegexes.any { it.containsMatchIn(text) }
}
