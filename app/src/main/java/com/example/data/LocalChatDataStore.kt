package com.example.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.OmniUseRoomDatabase
import com.example.data.local.RoomChatDataStore
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.chatHistoryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "omniuse_chat_history"
)

data class LocalStorageStats(
    val sessionCount: Int = 0,
    val messageCount: Int = 0
)

class LocalChatDataStore private constructor(
    val roomStore: RoomChatDataStore?,
    private val dataStore: DataStore<Preferences>?
) {
    constructor(context: Context) : this(
        roomStore = RoomChatDataStore(OmniUseRoomDatabase.getInstance(context)),
        dataStore = null
    )

    constructor(db: OmniUseRoomDatabase) : this(
        roomStore = RoomChatDataStore(db),
        dataStore = null
    )

    constructor(roomStore: RoomChatDataStore) : this(
        roomStore = roomStore,
        dataStore = null
    )

    internal constructor(dataStore: DataStore<Preferences>) : this(
        roomStore = null,
        dataStore = dataStore
    )

    private fun sessionsKey(userId: String) = stringPreferencesKey("sessions_$userId")
    private fun messagesKey(userId: String, sessionId: String) =
        stringPreferencesKey("messages_${userId}_$sessionId")
    private fun activeSessionKey(userId: String) = stringPreferencesKey("active_session_$userId")
    private fun sessionVoiceKey(userId: String, sessionId: String) =
        stringPreferencesKey("voice_${userId}_$sessionId")

    private val safeData: Flow<Preferences>
        get() = (dataStore ?: error("DataStore is not initialized")).data.catch { exception ->
            if (exception is IOException) {
                Log.w(TAG, "Error reading DataStore chat history", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    fun observeSessions(userId: String): Flow<List<ChatSession>> {
        roomStore?.let { return it.observeSessions(userId) }
        return safeData.map { prefs ->
            decodeSessions(prefs[sessionsKey(userId)])
        }
    }

    suspend fun getSessions(userId: String): List<ChatSession> {
        roomStore?.let { return it.getSessions(userId) }
        return observeSessions(userId).first()
    }

    suspend fun saveSessions(userId: String, sessions: List<ChatSession>) {
        roomStore?.let { return it.saveSessions(userId, sessions) }
        val sorted = sessions.sortedByDescending {
            it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L
        }
        val encoded = encodeSessions(sorted)
        dataStore?.edit { prefs ->
            prefs[sessionsKey(userId)] = encoded
        }
    }

    suspend fun upsertSession(userId: String, session: ChatSession) {
        roomStore?.let { return it.upsertSession(userId, session) }
        dataStore?.edit { prefs ->
            val current = decodeSessions(prefs[sessionsKey(userId)]).toMutableList()
            val index = current.indexOfFirst { it.id == session.id }
            if (index >= 0) {
                current[index] = session
            } else {
                current.add(0, session)
            }
            val sorted = current.sortedByDescending {
                it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L
            }
            prefs[sessionsKey(userId)] = encodeSessions(sorted)
        }
    }

    suspend fun updateSessionMode(userId: String, sessionId: String, modeId: Long) {
        roomStore?.let { return it.updateSessionMode(userId, sessionId, modeId) }
        dataStore?.edit { prefs ->
            val current = decodeSessions(prefs[sessionsKey(userId)]).toMutableList()
            val index = current.indexOfFirst { it.id == sessionId }
            if (index >= 0) {
                current[index] = current[index].copy(
                    modeId = modeId,
                    updatedAt = Timestamp.now()
                )
                val sorted = current.sortedByDescending {
                    it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L
                }
                prefs[sessionsKey(userId)] = encodeSessions(sorted)
            }
        }
    }

    fun observeMessages(userId: String, sessionId: String): Flow<List<ChatMessage>> {
        roomStore?.let { return it.observeMessages(userId, sessionId) }
        return safeData.map { prefs ->
            decodeMessages(prefs[messagesKey(userId, sessionId)])
        }
    }

    suspend fun getMessages(userId: String, sessionId: String): List<ChatMessage> {
        roomStore?.let { return it.getMessages(userId, sessionId) }
        return observeMessages(userId, sessionId).first()
    }

    suspend fun saveMessages(userId: String, sessionId: String, messages: List<ChatMessage>) {
        roomStore?.let { return it.saveMessages(userId, sessionId, messages) }
        val sorted = messages.sortedBy { it.sequence }
        val encoded = encodeMessages(sorted)
        dataStore?.edit { prefs ->
            prefs[messagesKey(userId, sessionId)] = encoded
        }
    }

    suspend fun appendMessage(
        userId: String,
        sessionId: String,
        message: ChatMessage,
        updatedTitle: String? = null
    ) {
        roomStore?.let { return it.appendMessage(userId, sessionId, message, updatedTitle) }
        dataStore?.edit { prefs ->
            val currentMessages = decodeMessages(prefs[messagesKey(userId, sessionId)])
                .filterNot { it.id == message.id }
                .toMutableList()
            currentMessages.add(message)
            val sortedMessages = currentMessages.sortedBy { it.sequence }
            prefs[messagesKey(userId, sessionId)] = encodeMessages(sortedMessages)

            val currentSessions = decodeSessions(prefs[sessionsKey(userId)]).toMutableList()
            val sessionIndex = currentSessions.indexOfFirst { it.id == sessionId }
            if (sessionIndex >= 0) {
                val existing = currentSessions[sessionIndex]
                val preview = message.text.replace('\n', ' ').take(240)
                val newTitle = if (!updatedTitle.isNullOrBlank()) {
                    updatedTitle.trim().take(120)
                } else {
                    existing.title
                }
                currentSessions[sessionIndex] = existing.copy(
                    title = newTitle,
                    modeId = message.modeId,
                    lastMessagePreview = preview,
                    updatedAt = message.createdAt ?: Timestamp.now()
                )
                val sortedSessions = currentSessions.sortedByDescending {
                    it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L
                }
                prefs[sessionsKey(userId)] = encodeSessions(sortedSessions)
            }
        }
    }

    suspend fun deleteSession(userId: String, sessionId: String) {
        roomStore?.let { return it.deleteSession(userId, sessionId) }
        dataStore?.edit { prefs ->
            val current = decodeSessions(prefs[sessionsKey(userId)])
                .filterNot { it.id == sessionId }
            prefs[sessionsKey(userId)] = encodeSessions(current)
            prefs.remove(messagesKey(userId, sessionId))
            prefs.remove(sessionVoiceKey(userId, sessionId))
            if (prefs[activeSessionKey(userId)] == sessionId) {
                prefs.remove(activeSessionKey(userId))
            }
        }
    }

    fun observeSessionVoice(userId: String, sessionId: String): Flow<CharacterVoiceConfig?> {
        roomStore?.let { return it.observeSessionVoice(userId, sessionId) }
        return safeData.map { prefs ->
            decodeVoiceConfig(prefs[sessionVoiceKey(userId, sessionId)])
        }
    }

    suspend fun getSessionVoice(userId: String, sessionId: String): CharacterVoiceConfig? {
        roomStore?.let { return it.getSessionVoice(userId, sessionId) }
        return observeSessionVoice(userId, sessionId).first()
    }

    suspend fun saveSessionVoice(userId: String, sessionId: String, config: CharacterVoiceConfig) {
        roomStore?.let { return it.saveSessionVoice(userId, sessionId, config) }
        val encoded = encodeVoiceConfig(config)
        dataStore?.edit { prefs ->
            prefs[sessionVoiceKey(userId, sessionId)] = encoded
        }
    }

    suspend fun getLastActiveSessionId(userId: String): String? {
        roomStore?.let { return it.getLastActiveSessionId(userId) }
        return safeData.map { prefs -> prefs[activeSessionKey(userId)] }.first()
    }

    suspend fun setLastActiveSessionId(userId: String, sessionId: String?) {
        roomStore?.let { return it.setLastActiveSessionId(userId, sessionId) }
        dataStore?.edit { prefs ->
            if (sessionId.isNullOrBlank()) {
                prefs.remove(activeSessionKey(userId))
            } else {
                prefs[activeSessionKey(userId)] = sessionId
            }
        }
    }

    fun observeCustomCharacters(userId: String): Flow<List<CustomCharacter>> {
        roomStore?.let { return it.observeCustomCharacters(userId) }
        return kotlinx.coroutines.flow.flowOf(emptyList())
    }

    suspend fun getCustomCharacters(userId: String): List<CustomCharacter> {
        roomStore?.let { return it.getCustomCharacters(userId) }
        return emptyList()
    }

    suspend fun getCustomCharacterById(userId: String, id: String): CustomCharacter? {
        roomStore?.let { return it.getCustomCharacterById(userId, id) }
        return null
    }

    suspend fun upsertCustomCharacter(userId: String, character: CustomCharacter) {
        val target = if (character.userId.isBlank()) character.copy(userId = userId) else character
        roomStore?.upsertCustomCharacter(userId, target)
    }

    suspend fun upsertCustomCharacter(character: CustomCharacter) {
        roomStore?.upsertCustomCharacter(character)
    }

    suspend fun deleteCustomCharacter(userId: String, id: String) {
        roomStore?.deleteCustomCharacter(userId, id)
    }

    suspend fun getAllSessionsWithMessages(userId: String): List<Pair<ChatSession, List<ChatMessage>>> {
        roomStore?.let { return it.getAllSessionsWithMessages(userId) }
        val prefs = safeData.first()
        val sessions = decodeSessions(prefs[sessionsKey(userId)])
        return sessions.map { session ->
            session to decodeMessages(prefs[messagesKey(userId, session.id)])
        }
    }

    fun observeLocalStorageStats(userId: String): Flow<LocalStorageStats> {
        roomStore?.let { return it.observeLocalStorageStats(userId) }
        return safeData.map { prefs ->
            val sessions = decodeSessions(prefs[sessionsKey(userId)])
            val totalMessages = sessions.sumOf { session ->
                decodeMessages(prefs[messagesKey(userId, session.id)]).size
            }
            LocalStorageStats(
                sessionCount = sessions.size,
                messageCount = totalMessages
            )
        }
    }

    fun observeSearchHistory(userId: String, query: String): Flow<List<ChatSearchResult>> {
        roomStore?.let { return it.observeSearchHistory(userId, query) }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return safeData.map { prefs ->
            searchPrefs(prefs, userId, trimmed)
        }
    }

    suspend fun searchHistory(userId: String, query: String): List<ChatSearchResult> {
        roomStore?.let { return it.searchHistory(userId, query) }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return searchPrefs(safeData.first(), userId, trimmed)
    }

    private fun searchPrefs(
        prefs: Preferences,
        userId: String,
        trimmedQuery: String
    ): List<ChatSearchResult> {
        val sessions = decodeSessions(prefs[sessionsKey(userId)])
        return sessions.mapNotNull { session ->
            val messages = decodeMessages(prefs[messagesKey(userId, session.id)])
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

    private fun encodeSessions(sessions: List<ChatSession>): String {
        val array = JSONArray()
        sessions.forEach { s ->
            val obj = JSONObject()
            obj.put("id", s.id)
            obj.put("userId", s.userId)
            obj.put("title", s.title)
            obj.put("modeId", s.modeId)
            obj.put("lastMessagePreview", s.lastMessagePreview)
            s.createdAt?.let {
                obj.put("createdAtSec", it.seconds)
                obj.put("createdAtNano", it.nanoseconds)
            }
            s.updatedAt?.let {
                obj.put("updatedAtSec", it.seconds)
                obj.put("updatedAtNano", it.nanoseconds)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeSessions(raw: String?): List<ChatSession> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            val list = mutableListOf<ChatSession>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val created = if (obj.has("createdAtSec")) {
                    Timestamp(obj.getLong("createdAtSec"), obj.optInt("createdAtNano", 0))
                } else null
                val updated = if (obj.has("updatedAtSec")) {
                    Timestamp(obj.getLong("updatedAtSec"), obj.optInt("updatedAtNano", 0))
                } else null
                list.add(
                    ChatSession(
                        id = obj.getString("id"),
                        userId = obj.optString("userId", ""),
                        title = obj.optString("title", "Conversation"),
                        modeId = obj.optLong("modeId", 1L),
                        lastMessagePreview = obj.optString("lastMessagePreview", ""),
                        createdAt = created,
                        updatedAt = updated
                    )
                )
            }
            list.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
        } catch (e: Exception) {
            Log.w(TAG, "Failed decoding sessions from DataStore", e)
            emptyList()
        }
    }

    private fun encodeMessages(messages: List<ChatMessage>): String {
        val array = JSONArray()
        messages.forEach { m ->
            val obj = JSONObject()
            obj.put("id", m.id)
            obj.put("userId", m.userId)
            obj.put("sessionId", m.sessionId)
            obj.put("role", m.role)
            obj.put("modeId", m.modeId)
            obj.put("text", m.text)
            obj.put("medicalDisclaimer", m.medicalDisclaimer)
            obj.put("sequence", m.sequence)
            m.createdAt?.let {
                obj.put("createdAtSec", it.seconds)
                obj.put("createdAtNano", it.nanoseconds)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeMessages(raw: String?): List<ChatMessage> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            val list = mutableListOf<ChatMessage>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val created = if (obj.has("createdAtSec")) {
                    Timestamp(obj.getLong("createdAtSec"), obj.optInt("createdAtNano", 0))
                } else null
                list.add(
                    ChatMessage(
                        id = obj.getString("id"),
                        userId = obj.optString("userId", ""),
                        sessionId = obj.optString("sessionId", ""),
                        role = obj.optString("role", "user"),
                        modeId = obj.optLong("modeId", 1L),
                        text = obj.optString("text", ""),
                        medicalDisclaimer = obj.optBoolean("medicalDisclaimer", false),
                        sequence = obj.optLong("sequence", 0L),
                        createdAt = created
                    )
                )
            }
            list.sortedBy { it.sequence }
        } catch (e: Exception) {
            Log.w(TAG, "Failed decoding messages from DataStore", e)
            emptyList()
        }
    }

    private fun encodeVoiceConfig(config: CharacterVoiceConfig): String {
        val obj = JSONObject()
        obj.put("preset", config.preset.name)
        config.customPitch?.let { obj.put("customPitch", it.toDouble()) }
        config.customSpeechRate?.let { obj.put("customSpeechRate", it.toDouble()) }
        config.deviceVoiceName?.let { obj.put("deviceVoiceName", it) }
        return obj.toString()
    }

    private fun decodeVoiceConfig(raw: String?): CharacterVoiceConfig? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            val presetName = obj.optString("preset", CharacterVoicePreset.NATURAL.name)
            val preset = CharacterVoicePreset.entries.firstOrNull { it.name == presetName }
                ?: CharacterVoicePreset.NATURAL
            val pitch = if (obj.has("customPitch")) obj.getDouble("customPitch").toFloat() else 1.0f
            val rate = if (obj.has("customSpeechRate")) obj.getDouble("customSpeechRate").toFloat() else 1.0f
            val devVoice = if (obj.has("deviceVoiceName")) obj.getString("deviceVoiceName") else null
            CharacterVoiceConfig(
                preset = preset,
                customPitch = pitch,
                customSpeechRate = rate,
                deviceVoiceName = devVoice
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed decoding voice config from DataStore", e)
            null
        }
    }

    companion object {
        const val TAG = "LocalChatDataStore"
    }
}
