package com.vimalchaudhary07.neurogenai.di

import android.content.Context
import androidx.room.Room
import com.vimalchaudhary07.neurogenai.data.local.ChatDao
import com.vimalchaudhary07.neurogenai.data.local.MoodEntryDao
import com.vimalchaudhary07.neurogenai.data.local.NeuroGenDatabase
import com.vimalchaudhary07.neurogenai.data.local.UserProfileDao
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
            "neurogen.db",
        )
            .openHelperFactory(SupportOpenHelperFactory(passphraseManager.getOrCreatePassphrase()))
            .fallbackToDestructiveMigration(false)
            .build()
    }

    @Provides
    fun provideUserProfileDao(database: NeuroGenDatabase): UserProfileDao = database.userProfileDao()

    @Provides
    fun provideChatDao(database: NeuroGenDatabase): ChatDao = database.chatDao()

    @Provides
    fun provideMoodEntryDao(database: NeuroGenDatabase): MoodEntryDao = database.moodEntryDao()
}
