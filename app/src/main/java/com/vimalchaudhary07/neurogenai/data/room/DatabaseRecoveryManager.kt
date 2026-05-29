package com.vimalchaudhary07.neurogenai.data.room

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.vimalchaudhary07.neurogenai.data.room.dao.*
import com.vimalchaudhary07.neurogenai.data.room.entity.*
import com.vimalchaudhary07.neurogenai.security.DatabaseKeyManager
import com.vimalchaudhary07.neurogenai.security.SecurePreferencesManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/**
 * Manages all JSON-based backup and restore operations.
 *
 * Backup format (schemaVersion=2):
 *   - All Room entities (userProfile, chatSessions, chatMessages,
 *     moodEntries, journalEntries, wearableSnapshots)
 *   - Preferences block: pinHash, biometricEnabled, onboardingComplete
 *   - Metadata: timestamp, schemaVersion, appVersion
 *
 * Restore flow:
 *   1. Parse JSON
 *   2. Insert all Room rows (IGNORE strategy preserves existing rows)
 *   3. Restore preferences block
 *   4. setOnboardingComplete(true)
 */
@Singleton
class DatabaseRecoveryManager @Inject constructor(
    private val userProfileDaoProvider: Provider<UserProfileDao>,
    private val chatSessionDaoProvider: Provider<ChatSessionDao>,
    private val chatMessageDaoProvider: Provider<ChatMessageDao>,
    private val moodEntryDaoProvider: Provider<MoodEntryDao>,
    private val journalEntryDaoProvider: Provider<JournalEntryDao>,
    private val wearableSnapshotDaoProvider: Provider<WearableSnapshotDao>,
    private val databaseHolder: DatabaseHolder,
    private val preferencesManager: SecurePreferencesManager,
) {

    companion object {
        const val BACKUP_FILENAME = "neurogenai_backup.json"
        const val TAG = "DB_DEBUG"
        const val SCHEMA_VERSION = 2
    }

    // ── Backup directory helpers ──────────────────────────────────────────────

    private fun getPrivateBackupDir(context: Context): File {
        val dir = File(context.filesDir, "db_backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    // ── Export / Backup ───────────────────────────────────────────────────────

    /**
     * Exports all user data (Room + preferences) to a JSON file.
     *
     * Steps:
     *   1. WAL FULL checkpoint — flushes all pending writes into the main DB file
     *   2. Build JSON including preferences block (PIN hash, biometric, onboarding)
     *   3. Save to public Downloads (Android 10+ via MediaStore, else direct file)
     *   4. Save private fallback copy in app filesDir
     *
     * Returns the display path of the saved file, or null on failure.
     */
    suspend fun backupDatabase(context: Context): String? {
        return try {
            Log.d(TAG, "$TAG: Starting export — running WAL checkpoint first...")

            // Step 1: Checkpoint WAL so ALL recent writes are in the DB file
            databaseHolder.checkpoint()

            Log.d(TAG, "$TAG: Building backup JSON (schemaVersion=$SCHEMA_VERSION)...")
            val json = buildBackupJson()

            // Step 2: Save to public Downloads (primary — user-visible, survives reinstall)
            val publicPath = saveToPublicDownloads(context, json)
            if (publicPath != null) {
                Log.d(TAG, "$TAG: Backup saved to Downloads: $publicPath")
            } else {
                Log.w(TAG, "$TAG: Could not save to public Downloads, using private fallback.")
            }

            // Step 3: Always save a private copy as restore fallback
            val privateDir = getPrivateBackupDir(context)
            val privateFile = File(privateDir, BACKUP_FILENAME)
            val tempFile = File(privateDir, "$BACKUP_FILENAME.tmp")
            tempFile.writeText(json)
            tempFile.renameTo(privateFile)
            Log.d(TAG, "$TAG: Private backup saved: ${privateFile.absolutePath}")

            Log.d(TAG, "$TAG: Export completed successfully!")
            publicPath ?: "Internal storage (private fallback)"
        } catch (e: Exception) {
            Log.e(TAG, "$TAG: Export failed: ${e.message}", e)
            null
        }
    }

    /**
     * Saves [json] to the public Downloads folder.
     * Android 10+: uses MediaStore (no WRITE_EXTERNAL_STORAGE needed).
     * Android 9-: writes directly to the filesystem.
     */
    private fun saveToPublicDownloads(context: Context, json: String): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver

                // Remove existing file with same name
                val existing = resolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Downloads._ID),
                    "${MediaStore.Downloads.DISPLAY_NAME} = ?",
                    arrayOf(BACKUP_FILENAME),
                    null
                )
                existing?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID))
                        val uri = Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id.toString())
                        resolver.delete(uri, null, null)
                    }
                }

                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, BACKUP_FILENAME)
                    put(MediaStore.Downloads.MIME_TYPE, "application/json")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return null

                resolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                }

                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)

                "Downloads/$BACKUP_FILENAME"
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val file = File(downloadsDir, BACKUP_FILENAME)
                file.writeText(json)
                file.absolutePath
            }
        } catch (e: Exception) {
            Log.e(TAG, "$TAG: Failed to write to Downloads: ${e.message}", e)
            null
        }
    }

    /**
     * Builds the complete backup JSON including ALL user data and preferences.
     * Schema version 2 adds the `preferences` block.
     */
    private suspend fun buildBackupJson(): String {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("timestamp", System.currentTimeMillis())
        root.put("appVersion", "1.0")

        // ── Preferences block (NEW in schemaVersion=2) ────────────────────────
        // Includes PIN hash, biometric flag, onboarding state.
        // Biometric Keystore keys are hardware-bound and cannot be backed up;
        // after restore, biometric is disabled and must be re-enabled manually.
        val prefsObj = JSONObject().apply {
            val pinHash = preferencesManager.getRawPinHash()
            put("pinHash", pinHash ?: JSONObject.NULL)
            put("biometricEnabled", false) // Keystore key can't be migrated — disable after restore
            put("onboardingComplete", preferencesManager.isOnboardingComplete())
        }
        root.put("preferences", prefsObj)

        // ── 1. User Profile ────────────────────────────────────────────────────
        val profile = userProfileDaoProvider.get().getProfile()
        if (profile != null) {
            val profileObj = JSONObject().apply {
                put("name", profile.name)
                put("createdAt", profile.createdAt)
                put("tonePreference", profile.tonePreference)
                put("sessionCount", profile.sessionCount)
                put("activeModelId", profile.activeModelId)
                put("moodStreak", profile.moodStreak)
                put("lastSessionAt", profile.lastSessionAt)
                put("age", profile.age ?: JSONObject.NULL)
                put("gender", profile.gender ?: JSONObject.NULL)
                put("goals", profile.goals)
                put("conditions", profile.conditions)
                put("therapyStyle", profile.therapyStyle)
                put("connectedWearable", profile.connectedWearable ?: JSONObject.NULL)
            }
            root.put("userProfile", profileObj)
        }

        // ── 2. Chat Sessions ───────────────────────────────────────────────────
        val sessions = chatSessionDaoProvider.get().getAllSessionsOnce()
        val sessionsArray = JSONArray()
        for (session in sessions) {
            sessionsArray.put(JSONObject().apply {
                put("id", session.id)
                put("startTime", session.startTime)
                put("endTime", session.endTime ?: JSONObject.NULL)
                put("summaryText", session.summaryText ?: JSONObject.NULL)
                put("dominantMood", session.dominantMood ?: JSONObject.NULL)
                put("messageCount", session.messageCount)
                put("isTrashed", session.isTrashed)
            })
        }
        root.put("chatSessions", sessionsArray)

        // ── 3. Chat Messages ───────────────────────────────────────────────────
        val messages = chatMessageDaoProvider.get().getAllMessagesOnce()
        val messagesArray = JSONArray()
        for (msg in messages) {
            messagesArray.put(JSONObject().apply {
                put("id", msg.id)
                put("sessionId", msg.sessionId)
                put("role", msg.role)
                put("content", msg.content)
                put("timestamp", msg.timestamp)
                put("isSavedQuote", msg.isSavedQuote)
            })
        }
        root.put("chatMessages", messagesArray)

        // ── 4. Mood Entries ────────────────────────────────────────────────────
        val moodEntries = moodEntryDaoProvider.get().getAll()
        val moodArray = JSONArray()
        for (mood in moodEntries) {
            moodArray.put(JSONObject().apply {
                put("id", mood.id)
                put("timestamp", mood.timestamp)
                put("score", mood.score)
                put("emotion", mood.emotion)
                put("note", mood.note ?: JSONObject.NULL)
            })
        }
        root.put("moodEntries", moodArray)

        // ── 5. Journal Entries ─────────────────────────────────────────────────
        val journalEntries = journalEntryDaoProvider.get().getAllEntriesOnce()
        val journalArray = JSONArray()
        for (journal in journalEntries) {
            journalArray.put(JSONObject().apply {
                put("id", journal.id)
                put("timestamp", journal.timestamp)
                put("content", journal.content)
                put("moodScore", journal.moodScore ?: JSONObject.NULL)
                put("aiInsight", journal.aiInsight ?: JSONObject.NULL)
            })
        }
        root.put("journalEntries", journalArray)

        // ── 6. Wearable Snapshots ──────────────────────────────────────────────
        val snapshots = wearableSnapshotDaoProvider.get().getAllSnapshotsOnce()
        val snapshotsArray = JSONArray()
        for (snap in snapshots) {
            snapshotsArray.put(JSONObject().apply {
                put("id", snap.id)
                put("sessionId", snap.sessionId ?: JSONObject.NULL)
                put("timestamp", snap.timestamp)
                put("heartRateBpm", snap.heartRateBpm ?: JSONObject.NULL)
                put("hrvRmssd", snap.hrvRmssd ?: JSONObject.NULL)
                put("stressScore", snap.stressScore ?: JSONObject.NULL)
                put("spO2", snap.spO2 ?: JSONObject.NULL)
                put("sleepQualityLastNight", snap.sleepQualityLastNight ?: JSONObject.NULL)
            })
        }
        root.put("wearableSnapshots", snapshotsArray)

        return root.toString(2)
    }

    // ── Restore / Import ──────────────────────────────────────────────────────

    /**
     * Restores data from backup JSON text (already read from a SAF-picked URI).
     * This is the primary restore entry point used by the SAF file picker flow.
     */
    suspend fun restoreFromJsonText(jsonText: String): Boolean = restoreFromJson(jsonText)

    /**
     * Restores data from backup JSON.
     * Search order:
     *   1. Private app backup directory
     *
     * Note: The SAF file picker flow (restoreFromJsonText) is the primary
     * restore path for user-initiated imports. This method is kept as a
     * programmatic fallback.
     */
    suspend fun restoreBackup(context: Context): Boolean {
        val privateFile = File(getPrivateBackupDir(context), BACKUP_FILENAME)
        if (privateFile.exists()) {
            Log.d(TAG, "$TAG: Found backup in private dir, restoring...")
            return restoreFromJson(privateFile.readText())
        }
        Log.w(TAG, "$TAG: Restore failed — no backup file found in private dir.")
        return false
    }

    /**
     * Core JSON parsing and DAO insertion + preferences restore logic.
     *
     * Handles both schemaVersion=1 (no preferences block) and
     * schemaVersion=2 (with preferences block) gracefully.
     */
    private suspend fun restoreFromJson(jsonText: String): Boolean {
        return try {
            val root = JSONObject(jsonText)
            val version = root.optInt("schemaVersion", root.optInt("version", 1))
            Log.d(TAG, "$TAG: Restoring backup schemaVersion=$version")

            // ── 1. Restore User Profile ────────────────────────────────────────
            if (root.has("userProfile")) {
                val p = root.getJSONObject("userProfile")
                val profile = UserProfile(
                    name = p.getString("name"),
                    createdAt = p.getLong("createdAt"),
                    tonePreference = p.optString("tonePreference", "warm"),
                    sessionCount = p.optInt("sessionCount", 0),
                    activeModelId = p.optString("activeModelId", ""),
                    moodStreak = p.optInt("moodStreak", 0),
                    lastSessionAt = p.optLong("lastSessionAt", 0L),
                    age = if (p.isNull("age")) null else p.getInt("age"),
                    gender = if (p.isNull("gender")) null else p.getString("gender"),
                    goals = p.optString("goals", ""),
                    conditions = p.optString("conditions", ""),
                    therapyStyle = p.optString("therapyStyle", "supportive"),
                    connectedWearable = if (p.isNull("connectedWearable")) null else p.getString("connectedWearable")
                )
                // IGNORE conflict: if a profile already exists, this is a no-op
                userProfileDaoProvider.get().insert(profile)
            }

            // ── 2. Restore Chat Sessions ───────────────────────────────────────
            val sessionsArray = root.optJSONArray("chatSessions")
            if (sessionsArray != null) {
                val dao = chatSessionDaoProvider.get()
                for (i in 0 until sessionsArray.length()) {
                    val s = sessionsArray.getJSONObject(i)
                    dao.insert(ChatSession(
                        id = s.getString("id"),
                        startTime = s.getLong("startTime"),
                        endTime = if (s.isNull("endTime")) null else s.getLong("endTime"),
                        summaryText = if (s.isNull("summaryText")) null else s.getString("summaryText"),
                        dominantMood = if (s.isNull("dominantMood")) null else s.getString("dominantMood"),
                        messageCount = s.optInt("messageCount", 0),
                        isTrashed = s.optBoolean("isTrashed", false)
                    ))
                }
            }

            // ── 3. Restore Chat Messages ───────────────────────────────────────
            val messagesArray = root.optJSONArray("chatMessages")
            if (messagesArray != null) {
                val dao = chatMessageDaoProvider.get()
                for (i in 0 until messagesArray.length()) {
                    val m = messagesArray.getJSONObject(i)
                    dao.insert(ChatMessage(
                        id = m.getString("id"),
                        sessionId = m.getString("sessionId"),
                        role = m.getString("role"),
                        content = m.getString("content"),
                        timestamp = m.getLong("timestamp"),
                        isSavedQuote = m.optBoolean("isSavedQuote", false)
                    ))
                }
            }

            // ── 4. Restore Mood Entries ────────────────────────────────────────
            val moodArray = root.optJSONArray("moodEntries")
            if (moodArray != null) {
                val dao = moodEntryDaoProvider.get()
                for (i in 0 until moodArray.length()) {
                    val m = moodArray.getJSONObject(i)
                    dao.insert(MoodEntry(
                        id = m.getString("id"),
                        timestamp = m.getLong("timestamp"),
                        score = m.getInt("score"),
                        emotion = m.getString("emotion"),
                        note = if (m.isNull("note")) null else m.getString("note")
                    ))
                }
            }

            // ── 5. Restore Journal Entries ─────────────────────────────────────
            val journalArray = root.optJSONArray("journalEntries")
            if (journalArray != null) {
                val dao = journalEntryDaoProvider.get()
                for (i in 0 until journalArray.length()) {
                    val j = journalArray.getJSONObject(i)
                    val journal = JournalEntry(
                        id = j.getString("id"),
                        timestamp = j.getLong("timestamp"),
                        content = j.getString("content"),
                        moodScore = if (j.isNull("moodScore")) null else j.getInt("moodScore"),
                        aiInsight = if (j.isNull("aiInsight")) null else j.getString("aiInsight")
                    )
                    dao.insert(journal)
                    val rowId = dao.getRowId(journal.id)
                    if (rowId != null) {
                        dao.insertFts(JournalEntryFts(
                            rowId = rowId,
                            entryId = journal.id,
                            content = journal.content,
                            aiInsight = journal.aiInsight ?: ""
                        ))
                    }
                }
            }

            // ── 6. Restore Wearable Snapshots ──────────────────────────────────
            val snapshotsArray = root.optJSONArray("wearableSnapshots")
            if (snapshotsArray != null) {
                val dao = wearableSnapshotDaoProvider.get()
                for (i in 0 until snapshotsArray.length()) {
                    val s = snapshotsArray.getJSONObject(i)
                    dao.insert(WearableSnapshot(
                        id = s.getString("id"),
                        sessionId = if (s.isNull("sessionId")) null else s.getString("sessionId"),
                        timestamp = s.getLong("timestamp"),
                        heartRateBpm = if (s.isNull("heartRateBpm")) null else s.getInt("heartRateBpm"),
                        hrvRmssd = if (s.isNull("hrvRmssd")) null else s.getDouble("hrvRmssd").toFloat(),
                        stressScore = if (s.isNull("stressScore")) null else s.getInt("stressScore"),
                        spO2 = if (s.isNull("spO2")) null else s.getDouble("spO2").toFloat(),
                        sleepQualityLastNight = if (s.isNull("sleepQualityLastNight")) null else s.getDouble("sleepQualityLastNight").toFloat()
                    ))
                }
            }

            // ── 7. Restore Preferences (schemaVersion >= 2) ────────────────────
            // schemaVersion=1 backups have no preferences block — safe defaults apply.
            if (version >= 2 && root.has("preferences")) {
                val prefs = root.getJSONObject("preferences")
                Log.d(TAG, "$TAG: Restoring preferences block from schemaVersion=2 backup")

                // Restore PIN hash if present
                val pinHash = if (prefs.isNull("pinHash")) null else prefs.optString("pinHash", null)
                if (!pinHash.isNullOrBlank()) {
                    preferencesManager.setRawPinHash(pinHash)
                    Log.d(TAG, "$TAG: PIN hash restored from backup")
                } else {
                    Log.d(TAG, "$TAG: No PIN hash in backup — app will open without PIN")
                }

                // Biometric: Keystore key is hardware-bound and cannot be migrated.
                // Always disable after restore; user must re-enrol.
                preferencesManager.setBiometricEnabled(false)
                Log.d(TAG, "$TAG: Biometric disabled after restore (Keystore key is device-bound)")
            }

            // ── 8. Mark onboarding complete ────────────────────────────────────
            // Always set this so the user enters the app directly after restore,
            // regardless of whether the backup's preferences block said true/false.
            preferencesManager.setOnboardingComplete(true)
            Log.d(TAG, "$TAG: onboardingComplete set to true after restore")

            Log.d(TAG, "$TAG: Restore completed successfully!")
            true
        } catch (e: Exception) {
            Log.e(TAG, "$TAG: Restore failed: ${e.message}", e)
            false
        }
    }

    // ── Database Reset ────────────────────────────────────────────────────────

    fun resetDatabase(context: Context, keyManager: DatabaseKeyManager) {
        val dbFile = context.getDatabasePath("neurogenai.db")
        try {
            if (dbFile.exists()) dbFile.delete()
            File(dbFile.path + "-wal").takeIf { it.exists() }?.delete()
            File(dbFile.path + "-shm").takeIf { it.exists() }?.delete()
            val preferences = context.getSharedPreferences("neurogen_secure_storage", Context.MODE_PRIVATE)
            preferences.edit().remove("encrypted_database_key").apply()
            Log.d(TAG, "$TAG: Database files deleted and keys reset.")
        } catch (e: Exception) {
            Log.e(TAG, "$TAG: Failed to reset database: ${e.message}")
        }
    }
}
