package com.vimalchaudhary07.neurogenai.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfile::class,
        ChatSession::class,
        ChatMessage::class,
        MoodEntry::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class NeuroGenDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun chatDao(): ChatDao
    abstract fun moodEntryDao(): MoodEntryDao
}
