package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.CustomCharacter
import com.google.firebase.Timestamp

@Entity(
    tableName = "custom_characters",
    indices = [
        Index(value = ["userId", "updatedAtSeconds"]),
        Index(value = ["userId", "id"])
    ]
)
data class CustomCharacterEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val tagline: String,
    val personaDescription: String,
    val systemInstructions: String,
    val avatarIconId: String,
    val colorAccentId: String,
    val createdAtSeconds: Long = 0L,
    val createdAtNanos: Int = 0,
    val updatedAtSeconds: Long = 0L,
    val updatedAtNanos: Int = 0
) {
    fun toDomain(): CustomCharacter = CustomCharacter(
        id = id,
        userId = userId,
        name = name,
        tagline = tagline,
        personaDescription = personaDescription,
        systemInstructions = systemInstructions,
        avatarIconId = avatarIconId,
        colorAccentId = colorAccentId,
        createdAt = if (createdAtSeconds > 0L) Timestamp(createdAtSeconds, createdAtNanos) else null,
        updatedAt = if (updatedAtSeconds > 0L) Timestamp(updatedAtSeconds, updatedAtNanos) else null
    )

    companion object {
        fun fromDomain(character: CustomCharacter): CustomCharacterEntity {
            val nowSec = System.currentTimeMillis() / 1000L
            val created = character.createdAt
            val updated = character.updatedAt
            return CustomCharacterEntity(
                id = character.id,
                userId = character.userId,
                name = character.name,
                tagline = character.tagline,
                personaDescription = character.personaDescription,
                systemInstructions = character.systemInstructions,
                avatarIconId = character.avatarIconId,
                colorAccentId = character.colorAccentId,
                createdAtSeconds = created?.seconds ?: nowSec,
                createdAtNanos = created?.nanoseconds ?: 0,
                updatedAtSeconds = updated?.seconds ?: nowSec,
                updatedAtNanos = updated?.nanoseconds ?: 0
            )
        }
    }
}
