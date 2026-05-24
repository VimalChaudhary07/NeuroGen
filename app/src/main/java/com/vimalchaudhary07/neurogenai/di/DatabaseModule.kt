package com.vimalchaudhary07.neurogenai.di

import android.content.Context
import androidx.room.Room
import com.vimalchaudhary07.neurogenai.data.room.NeuroGenDatabase
import com.vimalchaudhary07.neurogenai.data.room.dao.ChatMessageDao
import com.vimalchaudhary07.neurogenai.data.room.dao.ChatSessionDao
import com.vimalchaudhary07.neurogenai.data.room.dao.JournalEntryDao
import com.vimalchaudhary07.neurogenai.data.room.dao.MoodEntryDao
import com.vimalchaudhary07.neurogenai.data.room.dao.UserProfileDao
import com.vimalchaudhary07.neurogenai.data.room.dao.WearableSnapshotDao
import com.vimalchaudhary07.neurogenai.security.DatabasePassphraseManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        passphraseManager: DatabasePassphraseManager,
    ): NeuroGenDatabase {
        return Room.databaseBuilder(
            context,
            NeuroGenDatabase::class.java,
            "neurogenai.db",
        )
            .openHelperFactory(SupportOpenHelperFactory(passphraseManager.getOrCreatePassphrase()))
            .fallbackToDestructiveMigration(false)
            .build()
    }

    @Provides
    fun provideUserProfileDao(database: NeuroGenDatabase): UserProfileDao = database.userProfileDao()

    @Provides
    fun provideChatSessionDao(database: NeuroGenDatabase): ChatSessionDao = database.chatSessionDao()

    @Provides
    fun provideChatMessageDao(database: NeuroGenDatabase): ChatMessageDao = database.chatMessageDao()

    @Provides
    fun provideMoodEntryDao(database: NeuroGenDatabase): MoodEntryDao = database.moodEntryDao()

    @Provides
    fun provideJournalEntryDao(database: NeuroGenDatabase): JournalEntryDao = database.journalEntryDao()

    @Provides
    fun provideWearableSnapshotDao(database: NeuroGenDatabase): WearableSnapshotDao = database.wearableSnapshotDao()
}
