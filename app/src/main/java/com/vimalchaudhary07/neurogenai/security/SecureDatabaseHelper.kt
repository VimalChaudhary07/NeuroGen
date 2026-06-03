package com.vimalchaudhary07.neurogenai.security

import android.content.Context
import android.util.Log
import net.zetetic.database.sqlcipher.SQLiteDatabase

object SecureDatabaseHelper {
    fun validateDatabaseKey(context: Context, dbName: String, key: ByteArray, version: Int = 4): Boolean {
        val dbFile = context.getDatabasePath(dbName)
        if (!dbFile.exists()) return true
        
        try {
            System.loadLibrary("sqlcipher")
        } catch (e: Exception) {
            Log.e("DB_DEBUG", "DB_DEBUG: Failed to load libs in validateDatabaseKey: ${e.message}")
        }
        
        var db: SQLiteDatabase? = null
        return try {
            // Open the database file directly via SQLCipher's SQLiteDatabase.
            // Passes key as byte[] (ByteArray), null as CursorFactory, and null as SQLiteDatabaseHook.
            // This is 100% safe: it does NOT trigger any version checks, onUpgrade, or onDowngrade,
            // so the PRAGMA user_version is never modified, and no downgrade exception is ever thrown.
            db = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                key,
                null as SQLiteDatabase.CursorFactory?,
                SQLiteDatabase.OPEN_READONLY,
                null as net.zetetic.database.sqlcipher.SQLiteDatabaseHook?
            )
            Log.d("DB_DEBUG", "DB_DEBUG: SQLCipher decryption check passed via raw SQLiteDatabase.")
            true
        } catch (e: Exception) {
            Log.e("DB_DEBUG", "DB_DEBUG: SQLCipher decryption check failed: ${e.message}")
            false
        } finally {
            try {
                db?.close()
            } catch (ignored: Exception) {}
        }
    }
}
