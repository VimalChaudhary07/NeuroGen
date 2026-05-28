package com.vimalchaudhary07.neurogenai.security

import android.content.Context
import android.util.Log
import androidx.sqlite.db.SupportSQLiteOpenHelper
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

object SecureDatabaseHelper {
    fun validateDatabaseKey(context: Context, dbName: String, key: ByteArray): Boolean {
        val dbFile = context.getDatabasePath(dbName)
        if (!dbFile.exists()) return true
        
        try {
            System.loadLibrary("sqlcipher")
        } catch (e: Exception) {
            Log.e("DB_DEBUG", "DB_DEBUG: Failed to load libs in validateDatabaseKey: ${e.message}")
        }
        
        return try {
            val factory = SupportOpenHelperFactory(key)
            val config = SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
            val helper = factory.create(config)
            // Attempt to open the database file to verify key is correct
            val db = helper.writableDatabase
            db.close()
            Log.d("DB_DEBUG", "DB_DEBUG: SQLCipher decryption check passed via SupportOpenHelperFactory.")
            true
        } catch (e: Exception) {
            Log.e("DB_DEBUG", "DB_DEBUG: SQLCipher decryption check failed: ${e.message}")
            false
        }
    }
}
