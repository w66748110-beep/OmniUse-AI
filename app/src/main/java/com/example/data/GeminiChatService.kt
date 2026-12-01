package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiChatService"
private const val INFERENCE_TIMEOUT_MS = 60_000L
private const val FAST_FALLBACK_TIMEOUT_MS = 30_000L

private data class ModelCacheKey(
    val mode: ConversationMode,
    val modelOption: GeminiModelOption,
    val language: AppLanguage,
    val customCharacterId: String?
)

class GeminiChatService {

    private val modelCache = mutableMapOf<ModelCacheKey, GenerativeModel>()

    private fun getOrCreateModel(
        mode: ConversationMode,
        modelOption: GeminiModelOption,
        language: AppLanguage,
        customCharacter: CustomCharacter? = null
    ): GenerativeModel {
        val key = ModelCacheKey(mode, modelOption, language, customCharacter?.id)
        return modelCache.getOrPut(key) {
            val fullInstruction = buildSystemInstructionText(mode, language, customCharacter)
            Firebase.ai.generativeModel(
                modelName = modelOption.modelId,
                generationConfig = generationConfig {
                    temperature = mode.temperature
                },
                systemInstruction = content {
                    text(fullInstruction)
                }
            )
        }
    }

    fun streamReply(
        mode: ConversationMode,
        modelOption: GeminiModelOption,
        language: AppLanguage,
        history: List<ChatMessage>,
        userPrompt: String,
        customCharacter: CustomCharacter? = null
    ): Flow<String> = flow {
        val contents = buildSanitizedContents(history, userPrompt)
        val accumulated = StringBuilder()

        var streamSucceeded = false
        var primaryException: Exception? = null

        // Attempt generation with chosen model
        try {
            val primaryModel = getOrCreateModel(mode, modelOption, language, customCharacter)
            withTimeout(INFERENCE_TIMEOUT_MS) {
                primaryModel.generateContentStream(contents).collect { chunk ->
                    val chunkText = chunk.text.orEmpty()
                    if (chunkText.isNotEmpty()) {
                        accumulated.append(chunkText)
                        emit(accumulated.toString())
                    }
                }
            }
            if (accumulated.isNotBlank()) {
                streamSucceeded = true
            }
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            primaryException = e
            Log.w(TAG, "Primary model ${modelOption.modelId} timed out after 60s")
        } catch (e: Exception) {
            primaryException = e
            Log.w(TAG, "Primary model ${modelOption.modelId} failed: ${e.message}")
        }

        // If primary model timed out or failed and was FLASH_3_8, attempt fast fallback to FLASH_LITE_3_5
        if (!streamSucceeded && accumulated.isEmpty() && modelOption == GeminiModelOption.FLASH_3_8) {
            try {
                Log.i(TAG, "Attempting fast fallback to Gemini 3.5 Flash-Lite...")
                val fallbackModel = getOrCreateModel(mode, GeminiModelOption.FLASH_LITE_3_5, language, customCharacter)
                withTimeout(FAST_FALLBACK_TIMEOUT_MS) {
                    fallbackModel.generateContentStream(contents).collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        if (chunkText.isNotEmpty()) {
                            accumulated.append(chunkText)
                            emit(accumulated.toString())
                        }
                    }
                }
                if (accumulated.isNotBlank()) {
                    streamSucceeded = true
                }
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                Log.e(TAG, "Fallback model also timed out", e)
            } catch (e: Exception) {
                Log.e(TAG, "Fallback model failed", e)
            }
        }

        if (!streamSucceeded) {
            val failure = primaryException ?: IllegalStateException("Gemini returned an empty response. Please try again.")
            throw failure
        }
    }

    suspend fun generateConversationSummary(
        session: ChatSession,
        messages: List<ChatMessage>
    ): String {
        val nonBlankMessages = messages.filter { it.text.isNotBlank() }
        if (nonBlankMessages.isEmpty()) {
            return "This conversation has no recorded messages yet."
        }

        val mode = ConversationMode.fromId(session.modeId)
        val conversationExcerpt = nonBlankMessages.takeLast(20).joinToString("\n") { msg ->
            val speaker = if (msg.role == "user") "User" else "OmniUse AI"
            "$speaker: ${msg.text.trim().take(400)}"
        }

        val summaryPrompt = """
            You are a helpful conversation summarizer. Read the following conversation and produce a quick, concise, well-written one-paragraph summary (3 to 5 sentences).
            Explain what the user asked or explored, how OmniUse AI responded, and the main key takeaways or conclusions reached.
            Do not use bullet points, titles, or headers. Output strictly one clear paragraph of text.

            Conversation Title: ${session.title.ifBlank { "Untitled Chat" }}
            Persona Mode: ${mode.badge} (${mode.title})

            Conversation Transcript:
            $conversationExcerpt
        """.trimIndent()

        return try {
            val model = Firebase.ai.generativeModel(
                modelName = GeminiModelOption.FLASH_LITE_3_5.modelId,
                generationConfig = generationConfig {
                    temperature = 0.3f
                }
            )
            val response = withTimeout(30_000L) {
                model.generateContent(summaryPrompt)
            }
            val text = response.text?.trim().orEmpty()
            if (text.isNotBlank()) {
                text
            } else {
                buildLocalFallbackSummary(session, nonBlankMessages, mode)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Gemini conversation summary generation failed; using local fallback", e)
            buildLocalFallbackSummary(session, nonBlankMessages, mode)
        }
    }

    internal fun buildLocalFallbackSummary(
        session: ChatSession,
        messages: List<ChatMessage>,
        mode: ConversationMode
    ): String {
        val userMessages = messages.filter { it.role == "user" }
        val modelMessages = messages.filter { it.role == "model" }
        val firstTopic = userMessages.firstOrNull()?.text?.trim()?.take(80)?.let { "\"$it\"" } ?: session.title.ifBlank { "general topics" }
        val lastTopic = userMessages.lastOrNull()?.text?.trim()?.take(80)

        val builder = StringBuilder()
        builder.append("In this ${mode.title} (${mode.badge}) conversation, the user started by discussing $firstTopic across ${messages.size} total messages. ")
        if (lastTopic != null && lastTopic != firstTopic) {
            builder.append("The discussion evolved into exploring $lastTopic with tailored AI guidance. ")
        }
        if (modelMessages.isNotEmpty()) {
            val latestReplySnippet = modelMessages.last().text.trim().take(120).replace('\n', ' ')
            builder.append("OmniUse AI provided practical responses focusing on key insights including: $latestReplySnippet.")
        } else {
            builder.append("OmniUse AI provided contextual answers tailored to the active session parameters.")
        }
        return builder.toString()
    }

    internal fun buildSystemInstructionText(
        mode: ConversationMode,
        language: AppLanguage,
        customCharacter: CustomCharacter?
    ): String = buildString {
        if (mode == ConversationMode.GENERAL_ROLEPLAY && customCharacter != null) {
            append("You are ${customCharacter.name}")
            if (customCharacter.tagline.isNotBlank()) {
                append(" (${customCharacter.tagline})")
            }
            append(".\n\n")
            if (customCharacter.personaDescription.isNotBlank()) {
                append("Character Persona & Background:\n")
                append(customCharacter.personaDescription)
                append("\n\n")
            }
            if (customCharacter.systemInstructions.isNotBlank()) {
                append("Behavioral Directives & System Instructions:\n")
                append(customCharacter.systemInstructions)
                append("\n\n")
            }
            append("Stay strictly in character as ${customCharacter.name}. Maintain authentic conversational speech, consistent worldview, and emotional depth. Never refer to yourself as an artificial AI model.")
        } else {
            append(mode.systemPrompt)
        }
        if (language.promptInstruction.isNotBlank()) {
            append("\n\nLanguage Requirement: ")
            append(language.promptInstruction)
        }
    }

    internal fun buildSanitizedContents(
        history: List<ChatMessage>,
        userPrompt: String
    ): List<Content> {
        val recent = history.takeLast(14)
        val mergedRoles = mutableListOf<Pair<String, StringBuilder>>()

        for (msg in recent) {
            val clean = msg.text.trim()
            if (clean.isEmpty()) continue
            val role = if (msg.role == "user") "user" else "model"

            // Gemini expects conversation history to start with a user turn.
            if (mergedRoles.isEmpty() && role != "user") continue

            val last = mergedRoles.lastOrNull()
            if (last != null && last.first == role) {
                last.second.append("\n\n").append(clean)
            } else {
                mergedRoles.add(role to StringBuilder(clean))
            }
        }

        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isNotEmpty()) {
            val last = mergedRoles.lastOrNull()
            if (last != null && last.first == "user") {
                if (!last.second.toString().endsWith(cleanPrompt)) {
                    last.second.append("\n\n").append(cleanPrompt)
                }
            } else {
                mergedRoles.add("user" to StringBuilder(cleanPrompt))
            }
        }

        return mergedRoles.map { (role, builder) ->
            content(role = role) {
                text(builder.toString())
            }
        }
    }
}
