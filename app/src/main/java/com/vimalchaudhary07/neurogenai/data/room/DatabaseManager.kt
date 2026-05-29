package com.vimalchaudhary07.neurogenai.data.room

import android.content.Context
import android.util.Log
import com.vimalchaudhary07.neurogenai.security.DatabaseKeyManager
import com.vimalchaudhary07.neurogenai.security.SecureDatabaseHelper
import com.vimalchaudhary07.neurogenai.security.SecurePreferencesManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DatabaseManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val keyManager: DatabaseKeyManager,
    private val databaseHolder: DatabaseHolder,
    private val recoveryManager: DatabaseRecoveryManager,
    private val preferencesManager: SecurePreferencesManager,
) {
    private val _state = MutableStateFlow<DatabaseState>(DatabaseState.Uninitialized)
    val state: StateFlow<DatabaseState> = _state.asStateFlow()

    private fun closeDatabaseSafely() {
        try {
            Log.d("DB_DEBUG", "DB_DEBUG: Closing active database connection pool.")
            databaseHolder.forceCloseAndReset()
        } catch (e: Exception) {
            Log.e("DB_DEBUG", "DB_DEBUG: Error closing database: ${e.message}")
        }
    }

    suspend fun awaitInitialized() {
        state.first { it is DatabaseState.Success }
    }

    suspend fun initialize() = withContext(Dispatchers.IO) {
        if (_state.value is DatabaseState.Success) return@withContext

        // Only close the DB if it's in a bad state — never close a healthy open DB
        if (_state.value is DatabaseState.Error || _state.value is DatabaseState.Uninitialized) {
            closeDatabaseSafely()
        }

        Log.d("DB_DEBUG", "DB_DEBUG: Starting Database Staged Initialization (Stage 2)")
        _state.value = DatabaseState.Loading

        val key = try {
            keyManager.getOrCreateDatabaseKey()
        } catch (e: Exception) {
            Log.e("DB_DEBUG", "DB_DEBUG: Failed to get or create database key: ${e.message}")
            handleInitializationError(DatabaseErrorType.KEY_GEN_FAILED, "Decryption key generation failed.")
            return@withContext
        }

        // Stage 2: Minimal DB Decryption Validation before Room takes over
        val dbFile = context.getDatabasePath("neurogenai.db")
        if (dbFile.exists()) {
            val keyIsValid = SecureDatabaseHelper.validateDatabaseKey(context, "neurogenai.db", key)
            if (!keyIsValid) {
                Log.w("DB_DEBUG", "DB_DEBUG: Key validation failed for existing database file. Initiating recovery...")
                handleInitializationError(DatabaseErrorType.DECRYPTION_FAILED, "Secure database unlock failed. Key mismatch or corruption detected.")
                return@withContext
            }
        }

        // Try opening the database via Room to run migrations and verify schema integrity
        try {
            val db = databaseHolder.getDatabase()
            // Force database open and run migrations
            db.openHelper.writableDatabase

            val currentVersion = db.openHelper.writableDatabase.version
            Log.d("DB_DEBUG", "DB_DEBUG: Database opened successfully. Schema verified. currentVersion=$currentVersion")

            // NOTE: Do NOT auto-backup here — that would overwrite the user's
            // manual export with whatever is in the DB at launch time.

            _state.value = DatabaseState.Success
            Log.d("DB_DEBUG", "DB_DEBUG: dbRecovered - Database fully active.")
        } catch (e: Exception) {
            val msg = e.message ?: ""
            Log.e("DB_DEBUG", "DB_DEBUG: Database open or migration failed: $msg")
            
            // Parse hashes from message: "Room cannot verify the data integrity... Expected identity hash: ... Found: ..."
            val expectedHash = if (msg.contains("Expected:")) {
                msg.substringAfter("Expected:").substringBefore("\n").trim()
            } else if (msg.contains("Expected identity hash:")) {
                msg.substringAfter("Expected identity hash:").substringBefore("\n").trim()
            } else {
                "unknown"
            }

            val foundHash = if (msg.contains("Found:")) {
                msg.substringAfter("Found:").substringBefore("\n").trim()
            } else {
                "unknown"
            }
            
            Log.d("DB_DEBUG", "DB_DEBUG: expectedHash=$expectedHash | foundHash=$foundHash")
            Log.e("DB_DEBUG", "DB_DEBUG: migrationFailed - ${e.message}")
            
            handleInitializationError(DatabaseErrorType.MIGRATION_FAILED, "Database integrity check/migration failed: ${e.localizedMessage}")
        }
    }

    private fun handleInitializationError(type: DatabaseErrorType, message: String) {
        _state.value = DatabaseState.Error(type, message)
    }

    suspend fun resetDatabase() = withContext(Dispatchers.IO) {
        Log.d("DB_DEBUG", "DB_DEBUG: dbResetPerformed triggered by user/recovery")
        closeDatabaseSafely()
        recoveryManager.resetDatabase(context, keyManager)
        
        // Reset state to allow clean re-initialization
        _state.value = DatabaseState.Uninitialized
        
        // Re-initialize a clean database
        initialize()
    }

    suspend fun restoreBackup(): Boolean = withContext(Dispatchers.IO) {
        Log.d("DB_DEBUG", "DB_DEBUG: Attempting to restore database from JSON backup...")
        
        // Disable file restorations: delete/reset current DB first to make it a fresh start!
        closeDatabaseSafely()
        val dbFile = context.getDatabasePath("neurogenai.db")
        try {
            if (dbFile.exists()) dbFile.delete()
            val walFile = File(dbFile.path + "-wal")
            if (walFile.exists()) walFile.delete()
            val shmFile = File(dbFile.path + "-shm")
            if (shmFile.exists()) shmFile.delete()
        } catch (ignored: Exception) {}

        // Re-initialize a fresh, empty encrypted database
        _state.value = DatabaseState.Uninitialized
        initialize()
        
        // Now parse the backup JSON and restore the data into the fresh database!
        val restored = recoveryManager.restoreBackup(context)
        if (restored) {
            Log.d("DB_DEBUG", "DB_DEBUG: dbRecovered - Database backup restored successfully from JSON.")
            // Automatically mark onboarding as complete so user enters the app directly
            try {
                preferencesManager.setOnboardingComplete(true)
            } catch (e: Exception) {
                Log.e("DB_DEBUG", "Failed to mark onboarding as complete during restore: ${e.message}")
            }
            true
        } else {
            Log.e("DB_DEBUG", "DB_DEBUG: Restore failed. JSON parsing failed or file missing.")
            handleInitializationError(DatabaseErrorType.UNKNOWN, "Failed to restore backup. No valid backup exists.")
            false
        }
    }

    fun triggerEmergencyRecoveryForTesting() {
        handleInitializationError(DatabaseErrorType.UNKNOWN, "MANUAL EMERGENCY RECOVERY TRIGGERED FOR DIAGNOSTIC TESTING.")
    }

    suspend fun restoreBackupFromJson(jsonText: String): Boolean = withContext(Dispatchers.IO) {
        Log.d("DB_DEBUG", "DB_DEBUG: Restoring from pre-read JSON text...")

        // Close and delete existing DB files
        closeDatabaseSafely()
        val dbFile = context.getDatabasePath("neurogenai.db")
        try {
            if (dbFile.exists()) dbFile.delete()
            java.io.File(dbFile.path + "-wal").takeIf { it.exists() }?.delete()
            java.io.File(dbFile.path + "-shm").takeIf { it.exists() }?.delete()
        } catch (ignored: Exception) {}

        // Initialize fresh empty encrypted DB
        _state.value = DatabaseState.Uninitialized
        initialize()

        // Wait for DB to be ready before inserting rows
        val dbState = state.first { it is DatabaseState.Success || it is DatabaseState.Error }
        if (dbState is DatabaseState.Error) {
            Log.e("DB_DEBUG", "DB_DEBUG: DB init failed before JSON restore: ${dbState.message}")
            return@withContext false
        }

        // Restore JSON into fresh DB (includes preferences restoration)
        val restored = recoveryManager.restoreFromJsonText(jsonText)
        if (!restored) {
            Log.e("DB_DEBUG", "DB_DEBUG: JSON restore failed.")
            handleInitializationError(DatabaseErrorType.UNKNOWN, "Failed to restore from JSON.")
        } else {
            Log.d("DB_DEBUG", "DB_DEBUG: JSON restore succeeded.")
        }
        // NOTE: Do NOT call executeStartup() here — AppInitializationManager owns that.
        restored
    }
}
