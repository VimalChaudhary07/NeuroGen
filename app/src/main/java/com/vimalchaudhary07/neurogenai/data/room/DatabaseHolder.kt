package com.vimalchaudhary07.neurogenai.data.room

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.vimalchaudhary07.neurogenai.security.DatabaseKeyManager
import dagger.hilt.android.qualifiers.ApplicationContext
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DatabaseHolder @Inject constructor(
    @ApplicationContext private val context: Context,
    private val keyManager: DatabaseKeyManager,
) {
    @Volatile
    private var dbInstance: NeuroGenDatabase? = null

    @Synchronized
    fun getDatabase(): NeuroGenDatabase {
        var db = dbInstance
        if (db == null) {
            db = buildDatabase()
            dbInstance = db
        }
        return db
    }

    @Synchronized
    fun forceCloseAndReset() {
        try {
            dbInstance?.close()
            Log.d("DB_DEBUG", "DB_DEBUG: Database singleton connection pool closed successfully.")
        } catch (e: Exception) {
            Log.e("DB_DEBUG", "DB_DEBUG: Error closing database singleton: ${e.message}")
        }
        dbInstance = null
    }

    private fun buildDatabase(): NeuroGenDatabase {
        Log.d("DB_DEBUG", "DB_DEBUG: Building a fresh NeuroGenDatabase instance.")
        loadSqlCipherNativeLibrary()

        // Lazy open helper factory: only requests database decryption key
        // when Room database connection is opened on a background thread.
        val lazyOpenHelperFactory = object : SupportSQLiteOpenHelper.Factory {
            override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper {
                val key = keyManager.getOrCreateDatabaseKey()
                return SupportOpenHelperFactory(key).create(configuration)
            }
        }

        val builder = Room.databaseBuilder(
            context,
            NeuroGenDatabase::class.java,
            "neurogenai.db",
        )
            .openHelperFactory(lazyOpenHelperFactory)
            .addMigrations(*MigrationManager.ALL_MIGRATIONS)
        // NOTE: Do NOT add fallbackToDestructiveMigration — that silently wipes
        // all user data on any schema mismatch. Let the error propagate so it
        // can be caught and the user can restore from their backup instead.

        return builder.build()
    }

    @Synchronized
    private fun loadSqlCipherNativeLibrary() {
        if (!sqlCipherLoaded) {
            System.loadLibrary("sqlcipher")
            sqlCipherLoaded = true
        }
    }

    /**
     * Forces a WAL FULL checkpoint so all pending writes are flushed into the
     * main database file before export. Must be called before backupDatabase().
     */
    @Synchronized
    fun checkpoint() {
        val db = dbInstance ?: return
        try {
            db.openHelper.writableDatabase.execSQL("PRAGMA wal_checkpoint(FULL)")
            Log.d("DB_DEBUG", "DB_DEBUG: WAL checkpoint completed successfully.")
        } catch (e: Exception) {
            Log.e("DB_DEBUG", "DB_DEBUG: WAL checkpoint failed: ${e.message}")
        }
    }

    private var sqlCipherLoaded = false
}
