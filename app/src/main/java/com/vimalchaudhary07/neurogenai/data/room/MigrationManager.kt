package com.vimalchaudhary07.neurogenai.data.room

import android.util.Log
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object MigrationManager {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            Log.d("DB_DEBUG", "DB_DEBUG: migrationStarted from 1 to 2")
            try {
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
                Log.d("DB_DEBUG", "DB_DEBUG: migrationCompleted from 1 to 2")
            } catch (e: Exception) {
                Log.e("DB_DEBUG", "DB_DEBUG: migrationFailed from 1 to 2: ${e.message}")
                throw e
            }
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            Log.d("DB_DEBUG", "DB_DEBUG: migrationStarted from 2 to 3")
            try {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN age INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN gender TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN goals TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN conditions TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN therapyStyle TEXT NOT NULL DEFAULT 'supportive'")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN connectedWearable TEXT DEFAULT NULL")
                Log.d("DB_DEBUG", "DB_DEBUG: migrationCompleted from 2 to 3")
            } catch (e: Exception) {
                Log.e("DB_DEBUG", "DB_DEBUG: migrationFailed from 2 to 3: ${e.message}")
                throw e
            }
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            Log.d("DB_DEBUG", "DB_DEBUG: migrationStarted from 3 to 4")
            try {
                db.execSQL("ALTER TABLE chat_session ADD COLUMN isTrashed INTEGER NOT NULL DEFAULT 0")
                Log.d("DB_DEBUG", "DB_DEBUG: migrationCompleted from 3 to 4")
            } catch (e: Exception) {
                Log.e("DB_DEBUG", "DB_DEBUG: migrationFailed from 3 to 4: ${e.message}")
                throw e
            }
        }
    }

    val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
}
