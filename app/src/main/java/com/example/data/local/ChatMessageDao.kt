package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE userId = :userId AND sessionId = :sessionId ORDER BY sequence ASC")
    fun observeMessages(userId: String, sessionId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE userId = :userId AND sessionId = :sessionId ORDER BY sequence ASC")
    suspend fun getMessages(userId: String, sessionId: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<ChatMessageEntity>)

    @Query("DELETE FROM chat_messages WHERE userId = :userId AND sessionId = :sessionId")
    suspend fun deleteMessagesForSession(userId: String, sessionId: String)

    @Query("DELETE FROM chat_messages WHERE userId = :userId")
    suspend fun deleteAllUserMessages(userId: String)

    @Query("SELECT COUNT(*) FROM chat_messages WHERE userId = :userId")
    fun observeMessageCount(userId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM chat_messages WHERE userId = :userId")
    suspend fun getMessageCount(userId: String): Int

    @Query("SELECT * FROM chat_messages WHERE userId = :userId AND text LIKE '%' || :query || '%' ORDER BY sequence ASC")
    suspend fun searchMessagesByQuery(userId: String, query: String): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages WHERE userId = :userId ORDER BY sequence ASC")
    suspend fun getAllUserMessages(userId: String): List<ChatMessageEntity>
}
