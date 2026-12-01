package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomCharacterDao {
    @Query("SELECT * FROM custom_characters WHERE userId = :userId ORDER BY updatedAtSeconds DESC, createdAtSeconds DESC")
    fun observeCharacters(userId: String): Flow<List<CustomCharacterEntity>>

    @Query("SELECT * FROM custom_characters WHERE userId = :userId ORDER BY updatedAtSeconds DESC, createdAtSeconds DESC")
    suspend fun getCharacters(userId: String): List<CustomCharacterEntity>

    @Query("SELECT * FROM custom_characters WHERE userId = :userId AND id = :id LIMIT 1")
    suspend fun getCharacterById(userId: String, id: String): CustomCharacterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCharacter(character: CustomCharacterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCharacters(characters: List<CustomCharacterEntity>)

    @Query("DELETE FROM custom_characters WHERE userId = :userId AND id = :id")
    suspend fun deleteCharacter(userId: String, id: String)

    @Query("DELETE FROM custom_characters WHERE userId = :userId")
    suspend fun deleteAllUserCharacters(userId: String)
}
