package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        SessionVoiceEntity::class,
        ActiveSessionEntity::class,
        CustomCharacterEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class OmniUseRoomDatabase : RoomDatabase() {
    abstract fun chatSessionDao(): ChatSessionDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun sessionVoiceDao(): SessionVoiceDao
    abstract fun activeSessionDao(): ActiveSessionDao
    abstract fun customCharacterDao(): CustomCharacterDao

    companion object {
        @Volatile
        private var INSTANCE: OmniUseRoomDatabase? = null

        fun getInstance(context: Context): OmniUseRoomDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OmniUseRoomDatabase::class.java,
                    "omniuse_chat_room.db"
                )
                .fallbackToDestructiveMigration(dropAllTables = false)
                .build().also { INSTANCE = it }
            }

        fun createInMemory(context: Context): OmniUseRoomDatabase =
            Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                OmniUseRoomDatabase::class.java
            )
            .allowMainThreadQueries()
            .build()
    }
}
