package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatSessionDao {
    @Query("SELECT * FROM chat_sessions WHERE userId = :userId ORDER BY updatedAtSeconds DESC, createdAtSeconds DESC")
    fun observeSessions(userId: String): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE userId = :userId ORDER BY updatedAtSeconds DESC, createdAtSeconds DESC")
    suspend fun getSessions(userId: String): List<ChatSessionEntity>

    @Query("SELECT * FROM chat_sessions WHERE userId = :userId AND id = :sessionId LIMIT 1")
    suspend fun getSessionById(userId: String, sessionId: String): ChatSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: ChatSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSessions(sessions: List<ChatSessionEntity>)

    @Query("UPDATE chat_sessions SET modeId = :modeId, updatedAtSeconds = :updatedAtSec, updatedAtNanos = :updatedAtNano WHERE userId = :userId AND id = :sessionId")
    suspend fun updateSessionMode(userId: String, sessionId: String, modeId: Long, updatedAtSec: Long, updatedAtNano: Int)

    @Query("UPDATE chat_sessions SET title = :title, lastMessagePreview = :lastMessagePreview, updatedAtSeconds = :updatedAtSec, updatedAtNanos = :updatedAtNano WHERE userId = :userId AND id = :sessionId")
    suspend fun updateSessionMetadata(userId: String, sessionId: String, title: String, lastMessagePreview: String, updatedAtSec: Long, updatedAtNano: Int)

    @Query("DELETE FROM chat_sessions WHERE userId = :userId AND id = :sessionId")
    suspend fun deleteSession(userId: String, sessionId: String)

    @Query("DELETE FROM chat_sessions WHERE userId = :userId")
    suspend fun deleteAllUserSessions(userId: String)

    @Query("SELECT COUNT(*) FROM chat_sessions WHERE userId = :userId")
    fun observeSessionCount(userId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM chat_sessions WHERE userId = :userId")
    suspend fun getSessionCount(userId: String): Int
}
