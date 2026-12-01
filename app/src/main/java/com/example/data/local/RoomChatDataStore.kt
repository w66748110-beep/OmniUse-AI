package com.example.data.local

import com.example.data.CharacterVoiceConfig
import com.example.data.ChatMessage
import com.example.data.ChatSearchResult
import com.example.data.ChatSession
import com.example.data.CustomCharacter
import com.example.data.LocalStorageStats
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class RoomChatDataStore(
    private val db: OmniUseRoomDatabase
) {
    private val sessionDao = db.chatSessionDao()
    private val messageDao = db.chatMessageDao()
    private val voiceDao = db.sessionVoiceDao()
    private val activeDao = db.activeSessionDao()
    private val characterDao = db.customCharacterDao()

    fun observeSessions(userId: String): Flow<List<ChatSession>> =
        sessionDao.observeSessions(userId).map { list ->
            list.map { it.toDomain() }
        }

    suspend fun getSessions(userId: String): List<ChatSession> =
        sessionDao.getSessions(userId).map { it.toDomain() }

    suspend fun saveSessions(userId: String, sessions: List<ChatSession>) {
        val entities = sessions.map { session ->
            ChatSessionEntity.fromDomain(session.copy(userId = userId))
        }
        sessionDao.upsertSessions(entities)
    }

    suspend fun upsertSession(userId: String, session: ChatSession) {
        sessionDao.upsertSession(ChatSessionEntity.fromDomain(session.copy(userId = userId)))
    }

    suspend fun updateSessionMode(userId: String, sessionId: String, modeId: Long) {
        val nowSec = System.currentTimeMillis() / 1000L
        sessionDao.updateSessionMode(userId, sessionId, modeId, nowSec, 0)
    }

    fun observeMessages(userId: String, sessionId: String): Flow<List<ChatMessage>> =
        messageDao.observeMessages(userId, sessionId).map { list ->
            list.map { it.toDomain() }
        }

    suspend fun getMessages(userId: String, sessionId: String): List<ChatMessage> =
        messageDao.getMessages(userId, sessionId).map { it.toDomain() }

    suspend fun saveMessages(userId: String, sessionId: String, messages: List<ChatMessage>) {
        val entities = messages.map { msg ->
            ChatMessageEntity.fromDomain(msg.copy(userId = userId, sessionId = sessionId))
        }
        messageDao.insertMessages(entities)
    }

    suspend fun appendMessage(
        userId: String,
        sessionId: String,
        message: ChatMessage,
        updatedTitle: String? = null
    ) {
        val msgEntity = ChatMessageEntity.fromDomain(
            message.copy(userId = userId, sessionId = sessionId)
        )
        messageDao.insertMessage(msgEntity)

        val existing = sessionDao.getSessionById(userId, sessionId)
        val preview = message.text.replace('\n', ' ').take(240)
        val newTitle = if (!updatedTitle.isNullOrBlank()) {
            updatedTitle.trim().take(120)
        } else {
            existing?.title.orEmpty().ifBlank { "New Chat" }
        }
        val nowSec = message.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L)
        val nowNano = message.createdAt?.nanoseconds ?: 0

        if (existing != null) {
            sessionDao.updateSessionMetadata(
                userId = userId,
                sessionId = sessionId,
                title = newTitle,
                lastMessagePreview = preview,
                updatedAtSec = nowSec,
                updatedAtNano = nowNano
            )
        } else {
            sessionDao.upsertSession(
                ChatSessionEntity(
                    id = sessionId,
                    userId = userId,
                    title = newTitle,
                    modeId = message.modeId,
                    lastMessagePreview = preview,
                    createdAtSeconds = nowSec,
                    createdAtNanos = nowNano,
                    updatedAtSeconds = nowSec,
                    updatedAtNanos = nowNano
                )
            )
        }
    }

    suspend fun deleteSession(userId: String, sessionId: String) {
        sessionDao.deleteSession(userId, sessionId)
        messageDao.deleteMessagesForSession(userId, sessionId)
        voiceDao.deleteSessionVoice(userId, sessionId)
        val active = activeDao.getActiveSessionId(userId)
        if (active == sessionId) {
            activeDao.clearActiveSession(userId)
        }
    }

    fun observeSessionVoice(userId: String, sessionId: String): Flow<CharacterVoiceConfig?> =
        voiceDao.observeSessionVoice(userId, sessionId).map { it?.toDomain() }

    suspend fun getSessionVoice(userId: String, sessionId: String): CharacterVoiceConfig? =
        voiceDao.getSessionVoice(userId, sessionId)?.toDomain()

    suspend fun saveSessionVoice(userId: String, sessionId: String, config: CharacterVoiceConfig) {
        voiceDao.saveSessionVoice(
            SessionVoiceEntity.fromDomain(userId, sessionId, config)
        )
    }

    suspend fun getLastActiveSessionId(userId: String): String? =
        activeDao.getActiveSessionId(userId)

    suspend fun setLastActiveSessionId(userId: String, sessionId: String?) {
        if (sessionId.isNullOrBlank()) {
            activeDao.clearActiveSession(userId)
        } else {
            activeDao.setActiveSessionId(ActiveSessionEntity(userId, sessionId))
        }
    }

    suspend fun getAllSessionsWithMessages(userId: String): List<Pair<ChatSession, List<ChatMessage>>> {
        val sessions = sessionDao.getSessions(userId).map { it.toDomain() }
        return sessions.map { session ->
            val messages = messageDao.getMessages(userId, session.id).map { it.toDomain() }
            session to messages
        }
    }

    fun observeCustomCharacters(userId: String): Flow<List<CustomCharacter>> =
        characterDao.observeCharacters(userId).map { list ->
            list.map { it.toDomain() }
        }

    suspend fun getCustomCharacters(userId: String): List<CustomCharacter> =
        characterDao.getCharacters(userId).map { it.toDomain() }

    suspend fun getCustomCharacterById(userId: String, id: String): CustomCharacter? =
        characterDao.getCharacterById(userId, id)?.toDomain()

    suspend fun upsertCustomCharacter(userId: String, character: CustomCharacter) {
        val target = if (character.userId.isBlank()) character.copy(userId = userId) else character
        characterDao.upsertCharacter(CustomCharacterEntity.fromDomain(target))
    }

    suspend fun upsertCustomCharacter(character: CustomCharacter) {
        characterDao.upsertCharacter(CustomCharacterEntity.fromDomain(character))
    }

    suspend fun deleteCustomCharacter(userId: String, id: String) {
        characterDao.deleteCharacter(userId, id)
    }

    fun observeLocalStorageStats(userId: String): Flow<LocalStorageStats> =
        combine(
            sessionDao.observeSessionCount(userId),
            messageDao.observeMessageCount(userId)
        ) { sessions, messages ->
            LocalStorageStats(
                sessionCount = sessions,
                messageCount = messages
            )
        }

    fun observeSearchHistory(userId: String, query: String): Flow<List<ChatSearchResult>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return flowOf(emptyList())
        return observeSessions(userId).map { sessions ->
            searchSessionsInternal(userId, sessions, trimmed)
        }
    }

    suspend fun searchHistory(userId: String, query: String): List<ChatSearchResult> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val sessions = getSessions(userId)
        return searchSessionsInternal(userId, sessions, trimmed)
    }

    private suspend fun searchSessionsInternal(
        userId: String,
        sessions: List<ChatSession>,
        trimmedQuery: String
    ): List<ChatSearchResult> {
        return sessions.mapNotNull { session ->
            val messages = getMessages(userId, session.id)
            val titleMatches = countOccurrences(session.title, trimmedQuery)
            var totalMessageMatches = 0
            var bestMessage: ChatMessage? = null

            for (msg in messages) {
                val count = countOccurrences(msg.text, trimmedQuery)
                if (count > 0) {
                    totalMessageMatches += count
                    bestMessage = msg
                }
            }

            val previewMatches = if (totalMessageMatches == 0) {
                countOccurrences(session.lastMessagePreview, trimmedQuery)
            } else 0

            val totalMatches = titleMatches + totalMessageMatches + previewMatches
            if (totalMatches <= 0) return@mapNotNull null

            val snippet = when {
                bestMessage != null -> extractSnippet(bestMessage.text, trimmedQuery)
                session.lastMessagePreview.contains(trimmedQuery, ignoreCase = true) ->
                    extractSnippet(session.lastMessagePreview, trimmedQuery)
                else -> session.title
            }

            ChatSearchResult(
                session = session,
                matchedMessage = bestMessage,
                snippet = snippet,
                matchCount = totalMatches
            )
        }.sortedByDescending { it.matchCount }
    }

    private fun countOccurrences(source: String, query: String): Int {
        if (source.isEmpty() || query.isEmpty()) return 0
        var count = 0
        var idx = 0
        while (true) {
            val found = source.indexOf(query, startIndex = idx, ignoreCase = true)
            if (found < 0) break
            count++
            idx = found + query.length
        }
        return count
    }

    private fun extractSnippet(fullText: String, query: String): String {
        val cleaned = fullText.replace('\n', ' ').trim()
        val matchIndex = cleaned.indexOf(query, ignoreCase = true)
        if (matchIndex < 0) return cleaned.take(120)

        val start = (matchIndex - 32).coerceAtLeast(0)
        val end = (matchIndex + query.length + 48).coerceAtMost(cleaned.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < cleaned.length) "…" else ""
        return prefix + cleaned.substring(start, end).trim() + suffix
    }
}
