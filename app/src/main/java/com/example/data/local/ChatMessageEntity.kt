package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.ChatMessage
import com.google.firebase.Timestamp

@Entity(
    tableName = "chat_messages",
    indices = [
        Index(value = ["sessionId", "sequence"]),
        Index(value = ["userId", "sessionId"])
    ]
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val sessionId: String,
    val role: String,
    val modeId: Long,
    val text: String,
    val medicalDisclaimer: Boolean,
    val sequence: Long,
    val createdAtSeconds: Long = 0L,
    val createdAtNanos: Int = 0
) {
    fun toDomain(): ChatMessage = ChatMessage(
        id = id,
        userId = userId,
        sessionId = sessionId,
        role = role,
        modeId = modeId,
        text = text,
        medicalDisclaimer = medicalDisclaimer,
        sequence = sequence,
        createdAt = if (createdAtSeconds > 0L) Timestamp(createdAtSeconds, createdAtNanos) else null
    )

    companion object {
        fun fromDomain(msg: ChatMessage): ChatMessageEntity {
            val created = msg.createdAt
            val nowSec = System.currentTimeMillis() / 1000L
            return ChatMessageEntity(
                id = msg.id,
                userId = msg.userId,
                sessionId = msg.sessionId,
                role = msg.role,
                modeId = msg.modeId,
                text = msg.text,
                medicalDisclaimer = msg.medicalDisclaimer,
                sequence = msg.sequence,
                createdAtSeconds = created?.seconds ?: nowSec,
                createdAtNanos = created?.nanoseconds ?: 0
            )
        }
    }
}
