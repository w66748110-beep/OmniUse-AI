package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

class ChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val localStore: LocalChatDataStore,
    private val isGuestMode: Boolean = false
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = Firebase.auth,
        localStore = LocalChatDataStore(context.applicationContext)
    )

    private fun requireAuthorizedUid(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: error("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        return uid
    }

    suspend fun getLastActiveSessionId(userId: String): String? =
        localStore.getLastActiveSessionId(userId)

    suspend fun setLastActiveSessionId(userId: String, sessionId: String?) =
        localStore.setLastActiveSessionId(userId, sessionId)

    fun observeLocalStorageStats(userId: String): Flow<LocalStorageStats> =
        localStore.observeLocalStorageStats(userId)

    fun observeSessionVoice(userId: String, sessionId: String): Flow<CharacterVoiceConfig?> =
        localStore.observeSessionVoice(userId, sessionId)

    suspend fun saveSessionVoice(userId: String, sessionId: String, config: CharacterVoiceConfig) =
        localStore.saveSessionVoice(userId, sessionId, config)

    fun observeSearchHistory(userId: String, query: String): Flow<List<ChatSearchResult>> =
        localStore.observeSearchHistory(userId, query)

    suspend fun getAllSessionsWithMessages(userId: String): List<Pair<ChatSession, List<ChatMessage>>> =
        localStore.getAllSessionsWithMessages(userId)

    fun observeCustomCharacters(userId: String): Flow<List<CustomCharacter>> =
        localStore.observeCustomCharacters(userId)

    suspend fun getCustomCharacters(userId: String): List<CustomCharacter> =
        localStore.getCustomCharacters(userId)

    suspend fun getCustomCharacterById(userId: String, id: String): CustomCharacter? =
        localStore.getCustomCharacterById(userId, id)

    suspend fun saveCustomCharacter(userId: String, character: CustomCharacter) {
        val prepared = character.copy(
            userId = userId,
            updatedAt = Timestamp.now()
        )
        localStore.upsertCustomCharacter(prepared)
        if (!isGuestMode) {
            try {
                val authorizedUid = requireAuthorizedUid(userId)
                db.collection("users")
                    .document(authorizedUid)
                    .collection("custom_characters")
                    .document(prepared.id)
                    .set(prepared)
            } catch (e: Exception) {
                Log.w(TAG, "Failed syncing custom character to Firestore (saved locally)", e)
            }
        }
    }

    suspend fun deleteCustomCharacter(userId: String, characterId: String) {
        localStore.deleteCustomCharacter(userId, characterId)
        if (!isGuestMode) {
            try {
                val authorizedUid = requireAuthorizedUid(userId)
                db.collection("users")
                    .document(authorizedUid)
                    .collection("custom_characters")
                    .document(characterId)
                    .delete()
            } catch (e: Exception) {
                Log.w(TAG, "Failed deleting custom character from Firestore (deleted locally)", e)
            }
        }
    }

    fun observeSessions(userId: String): Flow<List<ChatSession>> = channelFlow {
        if (isGuestMode) {
            localStore.observeSessions(userId).collect { send(it) }
            return@channelFlow
        }
        var remoteChecked = false
        val initialCached = localStore.getSessions(userId)
        if (initialCached.isNotEmpty()) {
            send(initialCached)
        }

        launch {
            localStore.observeSessions(userId)
                .distinctUntilChanged()
                .collect { cached ->
                    if (cached.isNotEmpty() || remoteChecked) {
                        send(cached)
                    }
                }
        }

        try {
            db.collection("users")
                .document(userId)
                .collection("sessions")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .collect { snapshot ->
                    val remoteSessions = snapshot.toObjects(
                        ChatSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    remoteChecked = true
                    if (!snapshot.metadata.isFromCache || remoteSessions.isNotEmpty()) {
                        localStore.saveSessions(userId, remoteSessions)
                    }
                    val currentLocal = localStore.getSessions(userId)
                    if (remoteSessions.isEmpty() && currentLocal.isEmpty()) {
                        send(emptyList())
                    }
                }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Firestore observeSessions fallback to DataStore", e)
            val fallback = localStore.getSessions(userId)
            remoteChecked = true
            if (fallback.isNotEmpty()) {
                send(fallback)
            } else if (isOfflineError(e)) {
                send(emptyList())
            } else {
                throw e
            }
        }
    }.distinctUntilChanged()

    fun observeMessages(userId: String, sessionId: String): Flow<List<ChatMessage>> = channelFlow {
        if (isGuestMode) {
            localStore.observeMessages(userId, sessionId).collect { send(it) }
            return@channelFlow
        }
        var remoteChecked = false
        val initialCached = localStore.getMessages(userId, sessionId)
        if (initialCached.isNotEmpty()) {
            send(initialCached)
        }

        launch {
            localStore.observeMessages(userId, sessionId)
                .distinctUntilChanged()
                .collect { cached ->
                    if (cached.isNotEmpty() || remoteChecked) {
                        send(cached)
                    }
                }
        }

        try {
            db.collection("users")
                .document(userId)
                .collection("sessions")
                .document(sessionId)
                .collection("messages")
                .orderBy("sequence", Query.Direction.ASCENDING)
                .snapshots()
                .collect { snapshot ->
                    val remoteMessages = snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    remoteChecked = true
                    if (!snapshot.metadata.isFromCache || remoteMessages.isNotEmpty()) {
                        localStore.saveMessages(userId, sessionId, remoteMessages)
                    }
                    if (remoteMessages.isEmpty() && localStore.getMessages(userId, sessionId).isEmpty()) {
                        send(emptyList())
                    }
                }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Firestore observeMessages fallback to DataStore", e)
            val fallback = localStore.getMessages(userId, sessionId)
            remoteChecked = true
            if (fallback.isNotEmpty()) {
                send(fallback)
            } else if (isOfflineError(e)) {
                send(emptyList())
            } else {
                throw e
            }
        }
    }.distinctUntilChanged()

    suspend fun createSession(
        userId: String,
        mode: ConversationMode,
        title: String = "New ${mode.title} Chat",
        welcomeText: String = mode.welcomeMessage
    ): Result<String> {
        val basePath = "users/$userId/sessions"
        return try {
            val safeTitle = title.trim().ifBlank { "New Chat" }.take(120)
            val safeWelcome = welcomeText.trim().take(30_000)
            val preview = safeWelcome.replace('\n', ' ').take(240)

            if (isGuestMode) {
                val sessionId = UUID.randomUUID().toString()
                val now = Timestamp.now()
                localStore.upsertSession(
                    userId,
                    ChatSession(
                        id = sessionId,
                        userId = userId,
                        title = safeTitle,
                        modeId = mode.id,
                        lastMessagePreview = preview,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                if (safeWelcome.isNotEmpty()) {
                    localStore.appendMessage(
                        userId = userId,
                        sessionId = sessionId,
                        message = ChatMessage(
                            id = UUID.randomUUID().toString(),
                            userId = userId,
                            sessionId = sessionId,
                            role = "model",
                            modeId = mode.id,
                            text = safeWelcome,
                            medicalDisclaimer = false,
                            sequence = 0L,
                            createdAt = now
                        )
                    )
                }
                localStore.setLastActiveSessionId(userId, sessionId)
                return Result.success(sessionId)
            }

            val uid = requireAuthorizedUid(userId)

            val sessionRef = db.collection("users")
                .document(uid)
                .collection("sessions")
                .document()
            val messageRef = sessionRef.collection("messages").document()
            val now = Timestamp.now()

            // Save locally in DataStore immediately so the conversation is always recoverable.
            localStore.upsertSession(
                uid,
                ChatSession(
                    id = sessionRef.id,
                    userId = uid,
                    title = safeTitle,
                    modeId = mode.id,
                    lastMessagePreview = preview,
                    createdAt = now,
                    updatedAt = now
                )
            )
            if (safeWelcome.isNotEmpty()) {
                localStore.appendMessage(
                    userId = uid,
                    sessionId = sessionRef.id,
                    message = ChatMessage(
                        id = messageRef.id,
                        userId = uid,
                        sessionId = sessionRef.id,
                        role = "model",
                        modeId = mode.id,
                        text = safeWelcome,
                        medicalDisclaimer = false,
                        sequence = 0L,
                        createdAt = now
                    )
                )
            }
            localStore.setLastActiveSessionId(uid, sessionRef.id)

            val batch = db.batch()
            batch.set(
                sessionRef,
                mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "modeId" to mode.id,
                    "lastMessagePreview" to preview,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (safeWelcome.isNotEmpty()) {
                batch.set(
                    messageRef,
                    mapOf(
                        "userId" to uid,
                        "sessionId" to sessionRef.id,
                        "role" to "model",
                        "modeId" to mode.id,
                        "text" to safeWelcome,
                        "medicalDisclaimer" to false,
                        "sequence" to 0L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            try {
                withTimeoutOrNull(OFFLINE_WRITE_GRACE_MS) {
                    batch.commit().await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isOfflineError(e)) throw e
                Log.w(TAG, "Firestore offline during createSession; kept in DataStore", e)
            }
            Result.success(sessionRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, basePath)
            Result.failure(e)
        }
    }

    suspend fun updateSessionMode(
        userId: String,
        sessionId: String,
        mode: ConversationMode
    ): Result<Unit> {
        val docPath = "users/$userId/sessions/$sessionId"
        return try {
            require(sessionId.isNotBlank()) { "Session ID must not be blank" }
            if (isGuestMode) {
                localStore.updateSessionMode(userId, sessionId, mode.id)
                return Result.success(Unit)
            }
            val uid = requireAuthorizedUid(userId)
            localStore.updateSessionMode(uid, sessionId, mode.id)
            try {
                withTimeoutOrNull(OFFLINE_WRITE_GRACE_MS) {
                    db.collection("users")
                        .document(uid)
                        .collection("sessions")
                        .document(sessionId)
                        .update(
                            mapOf(
                                "modeId" to mode.id,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        .await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isOfflineError(e)) throw e
                Log.w(TAG, "Firestore offline during updateSessionMode; kept in DataStore", e)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun appendMessageAndTouchSession(
        userId: String,
        sessionId: String,
        role: String,
        modeId: Long,
        text: String,
        medicalDisclaimer: Boolean,
        sequence: Long,
        updatedTitle: String? = null
    ): Result<String> {
        val msgPath = "users/$userId/sessions/$sessionId/messages"
        return try {
            require(sessionId.isNotBlank()) { "Session ID must not be blank" }
            require(role == "user" || role == "model") { "Invalid message role: $role" }
            val safeText = text.trim().take(30_000)
            require(safeText.isNotEmpty()) { "Message text cannot be empty" }
            val preview = safeText.replace('\n', ' ').take(240)
            val safeSequence = sequence.coerceAtLeast(0L)

            if (isGuestMode) {
                val messageId = UUID.randomUUID().toString()
                localStore.appendMessage(
                    userId = userId,
                    sessionId = sessionId,
                    message = ChatMessage(
                        id = messageId,
                        userId = userId,
                        sessionId = sessionId,
                        role = role,
                        modeId = modeId,
                        text = safeText,
                        medicalDisclaimer = medicalDisclaimer,
                        sequence = safeSequence,
                        createdAt = Timestamp.now()
                    ),
                    updatedTitle = updatedTitle
                )
                return Result.success(messageId)
            }

            val uid = requireAuthorizedUid(userId)

            val sessionRef = db.collection("users")
                .document(uid)
                .collection("sessions")
                .document(sessionId)
            val messageRef = sessionRef.collection("messages").document()
            val now = Timestamp.now()

            // Persist locally in DataStore immediately.
            localStore.appendMessage(
                userId = uid,
                sessionId = sessionId,
                message = ChatMessage(
                    id = messageRef.id,
                    userId = uid,
                    sessionId = sessionId,
                    role = role,
                    modeId = modeId,
                    text = safeText,
                    medicalDisclaimer = medicalDisclaimer,
                    sequence = safeSequence,
                    createdAt = now
                ),
                updatedTitle = updatedTitle
            )

            val sessionUpdate = mutableMapOf<String, Any>(
                "modeId" to modeId,
                "lastMessagePreview" to preview,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!updatedTitle.isNullOrBlank()) {
                sessionUpdate["title"] = updatedTitle.trim().take(120)
            }

            val batch = db.batch()
            batch.set(
                messageRef,
                mapOf(
                    "userId" to uid,
                    "sessionId" to sessionId,
                    "role" to role,
                    "modeId" to modeId,
                    "text" to safeText,
                    "medicalDisclaimer" to medicalDisclaimer,
                    "sequence" to safeSequence,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(sessionRef, sessionUpdate)

            try {
                withTimeoutOrNull(OFFLINE_WRITE_GRACE_MS) {
                    batch.commit().await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isOfflineError(e)) throw e
                Log.w(TAG, "Firestore offline during appendMessage; kept in DataStore", e)
            }
            Result.success(messageRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, msgPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> {
        val docPath = "users/$userId/sessions/$sessionId"
        return try {
            require(sessionId.isNotBlank()) { "Session ID must not be blank" }
            if (isGuestMode) {
                localStore.deleteSession(userId, sessionId)
                return Result.success(Unit)
            }
            val uid = requireAuthorizedUid(userId)
            localStore.deleteSession(uid, sessionId)

            val sessionRef = db.collection("users")
                .document(uid)
                .collection("sessions")
                .document(sessionId)

            try {
                withTimeoutOrNull(OFFLINE_WRITE_GRACE_MS) {
                    val messagesSnap = sessionRef.collection("messages").get().await()
                    val messageDocs = messagesSnap.documents
                    for (chunk in messageDocs.chunked(400)) {
                        val batch = db.batch()
                        chunk.forEach { doc -> batch.delete(doc.reference) }
                        batch.commit().await()
                    }
                    sessionRef.delete().await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isOfflineError(e)) throw e
                Log.w(TAG, "Firestore offline during deleteSession; removed from DataStore", e)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun isOfflineError(error: Throwable): Boolean {
        val firestoreException = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return firestoreException?.code == FirebaseFirestoreException.Code.UNAVAILABLE
    }

    companion object {
        const val GUEST_USER_ID = "guest_local_user"
        private const val TAG = "ChatRepository"
        private const val OFFLINE_WRITE_GRACE_MS = 5_000L
    }
}
