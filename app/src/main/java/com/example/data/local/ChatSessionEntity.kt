package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.ChatSession
import com.google.firebase.Timestamp

@Entity(
    tableName = "chat_sessions",
    indices = [
        Index(value = ["userId", "updatedAtSeconds"]),
        Index(value = ["userId", "id"])
    ]
)
data class ChatSessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val modeId: Long,
    val lastMessagePreview: String,
    val createdAtSeconds: Long = 0L,
    val createdAtNanos: Int = 0,
    val updatedAtSeconds: Long = 0L,
    val updatedAtNanos: Int = 0
) {
    fun toDomain(): ChatSession = ChatSession(
        id = id,
        userId = userId,
        title = title,
        modeId = modeId,
        lastMessagePreview = lastMessagePreview,
        createdAt = if (createdAtSeconds > 0L) Timestamp(createdAtSeconds, createdAtNanos) else null,
        updatedAt = if (updatedAtSeconds > 0L) Timestamp(updatedAtSeconds, updatedAtNanos) else null
    )

    companion object {
        fun fromDomain(session: ChatSession): ChatSessionEntity {
            val created = session.createdAt
            val updated = session.updatedAt
            val nowSec = System.currentTimeMillis() / 1000L
            return ChatSessionEntity(
                id = session.id,
                userId = session.userId,
                title = session.title,
                modeId = session.modeId,
                lastMessagePreview = session.lastMessagePreview,
                createdAtSeconds = created?.seconds ?: nowSec,
                createdAtNanos = created?.nanoseconds ?: 0,
                updatedAtSeconds = updated?.seconds ?: nowSec,
                updatedAtNanos = updated?.nanoseconds ?: 0
            )
        }
    }
}
