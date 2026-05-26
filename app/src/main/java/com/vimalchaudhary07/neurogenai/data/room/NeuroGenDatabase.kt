package com.vimalchaudhary07.neurogenai.data.room

import androidx.room.Database
import androidx.room.RoomDatabase
import com.vimalchaudhary07.neurogenai.data.room.dao.ChatMessageDao
import com.vimalchaudhary07.neurogenai.data.room.dao.ChatSessionDao
import com.vimalchaudhary07.neurogenai.data.room.dao.JournalEntryDao
import com.vimalchaudhary07.neurogenai.data.room.dao.MoodEntryDao
import com.vimalchaudhary07.neurogenai.data.room.dao.UserProfileDao
import com.vimalchaudhary07.neurogenai.data.room.dao.WearableSnapshotDao
import com.vimalchaudhary07.neurogenai.data.room.entity.ChatMessage
import com.vimalchaudhary07.neurogenai.data.room.entity.ChatSession
import com.vimalchaudhary07.neurogenai.data.room.entity.JournalEntry
import com.vimalchaudhary07.neurogenai.data.room.entity.JournalEntryFts
import com.vimalchaudhary07.neurogenai.data.room.entity.MoodEntry
import com.vimalchaudhary07.neurogenai.data.room.entity.UserProfile
import com.vimalchaudhary07.neurogenai.data.room.entity.WearableSnapshot

@Database(
    entities = [
        UserProfile::class,
        ChatSession::class,
        ChatMessage::class,
        MoodEntry::class,
        JournalEntry::class,
        JournalEntryFts::class,
        WearableSnapshot::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class NeuroGenDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun chatSessionDao(): ChatSessionDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun moodEntryDao(): MoodEntryDao
    abstract fun journalEntryDao(): JournalEntryDao
    abstract fun wearableSnapshotDao(): WearableSnapshotDao
}
