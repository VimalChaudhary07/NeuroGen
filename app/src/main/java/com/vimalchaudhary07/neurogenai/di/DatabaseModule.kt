package com.vimalchaudhary07.neurogenai.di

import com.vimalchaudhary07.neurogenai.data.room.NeuroGenDatabase
import com.vimalchaudhary07.neurogenai.data.room.DatabaseHolder
import com.vimalchaudhary07.neurogenai.data.room.dao.ChatMessageDao
import com.vimalchaudhary07.neurogenai.data.room.dao.ChatSessionDao
import com.vimalchaudhary07.neurogenai.data.room.dao.JournalEntryDao
import com.vimalchaudhary07.neurogenai.data.room.dao.MoodEntryDao
import com.vimalchaudhary07.neurogenai.data.room.dao.UserProfileDao
import com.vimalchaudhary07.neurogenai.data.room.dao.WearableSnapshotDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    fun provideDatabase(databaseHolder: DatabaseHolder): NeuroGenDatabase {
        return databaseHolder.getDatabase()
    }

    @Provides
    fun provideUserProfileDao(databaseHolder: DatabaseHolder): UserProfileDao = 
        databaseHolder.getDatabase().userProfileDao()

    @Provides
    fun provideChatSessionDao(databaseHolder: DatabaseHolder): ChatSessionDao = 
        databaseHolder.getDatabase().chatSessionDao()

    @Provides
    fun provideChatMessageDao(databaseHolder: DatabaseHolder): ChatMessageDao = 
        databaseHolder.getDatabase().chatMessageDao()

    @Provides
    fun provideMoodEntryDao(databaseHolder: DatabaseHolder): MoodEntryDao = 
        databaseHolder.getDatabase().moodEntryDao()

    @Provides
    fun provideJournalEntryDao(databaseHolder: DatabaseHolder): JournalEntryDao = 
        databaseHolder.getDatabase().journalEntryDao()

    @Provides
    fun provideWearableSnapshotDao(databaseHolder: DatabaseHolder): WearableSnapshotDao = 
        databaseHolder.getDatabase().wearableSnapshotDao()
}
