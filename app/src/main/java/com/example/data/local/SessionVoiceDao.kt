package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionVoiceDao {
    @Query("SELECT * FROM session_voices WHERE userId = :userId AND sessionId = :sessionId LIMIT 1")
    fun observeSessionVoice(userId: String, sessionId: String): Flow<SessionVoiceEntity?>

    @Query("SELECT * FROM session_voices WHERE userId = :userId AND sessionId = :sessionId LIMIT 1")
    suspend fun getSessionVoice(userId: String, sessionId: String): SessionVoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSessionVoice(voice: SessionVoiceEntity)

    @Query("DELETE FROM session_voices WHERE userId = :userId AND sessionId = :sessionId")
    suspend fun deleteSessionVoice(userId: String, sessionId: String)
}
