package com.vimalchaudhary07.neurogenai.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.vimalchaudhary07.neurogenai.data.room.NeuroGenDatabase
import com.vimalchaudhary07.neurogenai.data.room.dao.ChatMessageDao
import com.vimalchaudhary07.neurogenai.data.room.dao.ChatSessionDao
import com.vimalchaudhary07.neurogenai.data.room.dao.JournalEntryDao
import com.vimalchaudhary07.neurogenai.data.room.dao.MoodEntryDao
import com.vimalchaudhary07.neurogenai.data.room.dao.UserProfileDao
import com.vimalchaudhary07.neurogenai.data.room.dao.WearableSnapshotDao
import com.vimalchaudhary07.neurogenai.security.DatabaseKeyManager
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
        keyManager: DatabaseKeyManager,
    ): NeuroGenDatabase {
        loadSqlCipherNativeLibrary()
        return Room.databaseBuilder(
            context,
            NeuroGenDatabase::class.java,
            "neurogenai.db",
        )
            .openHelperFactory(SupportOpenHelperFactory(keyManager.getOrCreateDatabaseKey()))
            .addMigrations(MIGRATION_1_2)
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

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS `journal_entry_fts`
                USING FTS4(
                    `entryId` TEXT NOT NULL,
                    `content` TEXT NOT NULL,
                    `aiInsight` TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO `journal_entry_fts`(`rowid`, `entryId`, `content`, `aiInsight`)
                SELECT rowid, id, content, IFNULL(aiInsight, '') FROM `journal_entry`
                """.trimIndent()
            )
        }
    }

    @Synchronized
    private fun loadSqlCipherNativeLibrary() {
        if (!sqlCipherLoaded) {
            System.loadLibrary("sqlcipher")
            sqlCipherLoaded = true
        }
    }

    private var sqlCipherLoaded = false
}
