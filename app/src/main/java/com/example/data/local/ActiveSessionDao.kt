package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ActiveSessionDao {
    @Query("SELECT sessionId FROM active_sessions WHERE userId = :userId LIMIT 1")
    suspend fun getActiveSessionId(userId: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setActiveSessionId(active: ActiveSessionEntity)

    @Query("DELETE FROM active_sessions WHERE userId = :userId")
    suspend fun clearActiveSession(userId: String)
}
