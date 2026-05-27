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
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            // true = wipe and recreate on unrecoverable schema mismatch.
            // Previously false caused an IllegalStateException on schema version conflicts
            // (e.g. dev builds vs. install) which propagated as Process.killProcess().
            .fallbackToDestructiveMigration(true)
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

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE user_profile ADD COLUMN age INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE user_profile ADD COLUMN gender TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE user_profile ADD COLUMN goals TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE user_profile ADD COLUMN conditions TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE user_profile ADD COLUMN therapyStyle TEXT NOT NULL DEFAULT 'supportive'")
            db.execSQL("ALTER TABLE user_profile ADD COLUMN connectedWearable TEXT DEFAULT NULL")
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
