package com.vimalchaudhary07.neurogenai.data.room

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.vimalchaudhary07.neurogenai.data.room.dao.*
import com.vimalchaudhary07.neurogenai.data.room.entity.*
import com.vimalchaudhary07.neurogenai.security.DatabaseKeyManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class DatabaseRecoveryManager @Inject constructor(
    private val userProfileDaoProvider: Provider<UserProfileDao>,
    private val chatSessionDaoProvider: Provider<ChatSessionDao>,
    private val chatMessageDaoProvider: Provider<ChatMessageDao>,
    private val moodEntryDaoProvider: Provider<MoodEntryDao>,
    private val journalEntryDaoProvider: Provider<JournalEntryDao>,
    private val wearableSnapshotDaoProvider: Provider<WearableSnapshotDao>,
) {

    companion object {
        const val BACKUP_FILENAME = "neurogenai_backup.json"
        const val TAG = "DB_DEBUG"
    }

    // ── Backup directory helpers ──────────────────────────────────────────────

    /**
     * Private app backup dir: survives Clear App Data? No — but doesn't need
     * storage permission either and is always available.
     * Used as secondary fallback for restore.
     */
    private fun getPrivateBackupDir(context: Context): File {
        val dir = File(context.filesDir, "db_backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * Primary export target: public Downloads folder.
     * Visible in the Files app. Survives app uninstall / data clear.
     */
    private fun getPublicDownloadsDir(): File? {
        return try {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!dir.exists()) dir.mkdirs()
            dir
        } catch (e: Exception) {
            Log.e(TAG, "$TAG: Cannot access public Downloads: ${e.message}")
            null
        }
    }

    // ── Export / Backup ───────────────────────────────────────────────────────

    /**
     * Exports all user data to a JSON file.
     * Saves to BOTH:
     *   1. Public Downloads folder (visible in Files app, survives reinstall)
     *   2. Private app directory (fallback for restore if Downloads is unavailable)
     *
     * Returns the path of the primary saved file, or null on failure.
     */
    suspend fun backupDatabase(context: Context): String? {
        return try {
            Log.d(TAG, "$TAG: Starting JSON Database Export...")
            val json = buildBackupJson()

            // 1. Save to public Downloads (primary — user-visible)
            val publicPath = saveToPublicDownloads(context, json)
            if (publicPath != null) {
                Log.d(TAG, "$TAG: Backup saved to Downloads: $publicPath")
            } else {
                Log.w(TAG, "$TAG: Could not save to public Downloads, falling back.")
            }

            // 2. Always save a private copy as fallback
            val privateDir = getPrivateBackupDir(context)
            val privateFile = File(privateDir, BACKUP_FILENAME)
            val tempFile = File(privateDir, "$BACKUP_FILENAME.tmp")
            tempFile.writeText(json)
            tempFile.renameTo(privateFile)
            Log.d(TAG, "$TAG: Private backup saved to: ${privateFile.absolutePath}")

            Log.d(TAG, "$TAG: Database JSON export completed successfully!")
            publicPath ?: privateFile.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "$TAG: Failed to back up database to JSON: ${e.message}", e)
            null
        }
    }

    /**
     * Saves [json] to the public Downloads folder.
     * On Android 10+ uses MediaStore (no permission needed for Downloads).
     * On older versions writes directly to the filesystem.
     */
    private fun saveToPublicDownloads(context: Context, json: String): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Android 10+: Use MediaStore — no permission needed for Downloads
                val resolver = context.contentResolver
                val existing = resolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Downloads._ID),
                    "${MediaStore.Downloads.DISPLAY_NAME} = ?",
                    arrayOf(BACKUP_FILENAME),
                    null
                )
                // Delete existing file with same name before writing new one
                existing?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID))
                        val uri = android.net.Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id.toString())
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
                // Android 9 and below: direct file write
                val downloadsDir = getPublicDownloadsDir() ?: return null
                val file = File(downloadsDir, BACKUP_FILENAME)
                file.writeText(json)
                file.absolutePath
            }
        } catch (e: Exception) {
            Log.e(TAG, "$TAG: Failed to write to Downloads: ${e.message}", e)
            null
        }
    }

    private suspend fun buildBackupJson(): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("timestamp", System.currentTimeMillis())

        // 1. User Profile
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

        // 2. Chat Sessions
        val sessions = chatSessionDaoProvider.get().getAllSessionsOnce()
        val sessionsArray = JSONArray()
        for (session in sessions) {
            val sessObj = JSONObject().apply {
                put("id", session.id)
                put("startTime", session.startTime)
                put("endTime", session.endTime ?: JSONObject.NULL)
                put("summaryText", session.summaryText ?: JSONObject.NULL)
                put("dominantMood", session.dominantMood ?: JSONObject.NULL)
                put("messageCount", session.messageCount)
                put("isTrashed", session.isTrashed)
            }
            sessionsArray.put(sessObj)
        }
        root.put("chatSessions", sessionsArray)

        // 3. Chat Messages
        val messages = chatMessageDaoProvider.get().getAllMessagesOnce()
        val messagesArray = JSONArray()
        for (msg in messages) {
            val msgObj = JSONObject().apply {
                put("id", msg.id)
                put("sessionId", msg.sessionId)
                put("role", msg.role)
                put("content", msg.content)
                put("timestamp", msg.timestamp)
                put("isSavedQuote", msg.isSavedQuote)
            }
            messagesArray.put(msgObj)
        }
        root.put("chatMessages", messagesArray)

        // 4. Mood Entries
        val moodEntries = moodEntryDaoProvider.get().getAll()
        val moodArray = JSONArray()
        for (mood in moodEntries) {
            val moodObj = JSONObject().apply {
                put("id", mood.id)
                put("timestamp", mood.timestamp)
                put("score", mood.score)
                put("emotion", mood.emotion)
                put("note", mood.note ?: JSONObject.NULL)
            }
            moodArray.put(moodObj)
        }
        root.put("moodEntries", moodArray)

        // 5. Journal Entries
        val journalEntries = journalEntryDaoProvider.get().getAllEntriesOnce()
        val journalArray = JSONArray()
        for (journal in journalEntries) {
            val journalObj = JSONObject().apply {
                put("id", journal.id)
                put("timestamp", journal.timestamp)
                put("content", journal.content)
                put("moodScore", journal.moodScore ?: JSONObject.NULL)
                put("aiInsight", journal.aiInsight ?: JSONObject.NULL)
            }
            journalArray.put(journalObj)
        }
        root.put("journalEntries", journalArray)

        // 6. Wearable Snapshots
        val snapshots = wearableSnapshotDaoProvider.get().getAllSnapshotsOnce()
        val snapshotsArray = JSONArray()
        for (snap in snapshots) {
            val snapObj = JSONObject().apply {
                put("id", snap.id)
                put("sessionId", snap.sessionId ?: JSONObject.NULL)
                put("timestamp", snap.timestamp)
                put("heartRateBpm", snap.heartRateBpm ?: JSONObject.NULL)
                put("hrvRmssd", snap.hrvRmssd ?: JSONObject.NULL)
                put("stressScore", snap.stressScore ?: JSONObject.NULL)
                put("spO2", snap.spO2 ?: JSONObject.NULL)
                put("sleepQualityLastNight", snap.sleepQualityLastNight ?: JSONObject.NULL)
            }
            snapshotsArray.put(snapObj)
        }
        root.put("wearableSnapshots", snapshotsArray)

        return root.toString(2)
    }

    // ── Restore / Import ──────────────────────────────────────────────────────

    /**
     * Restores data from backup JSON text (already read from any source).
     * This is the actual parsing + DAO insertion logic.
     */
    suspend fun restoreFromJsonText(jsonText: String): Boolean = restoreFromJson(jsonText)

    /**
     * Restores data from backup JSON.
     * Search order:
     *   1. Public Downloads folder (user's manually exported backup)
     *   2. Private app backup directory (fallback)
     */
    suspend fun restoreBackup(context: Context): Boolean {
        // Try public Downloads first
        val downloadsFile = findBackupInDownloads(context)
        if (downloadsFile != null) {
            Log.d(TAG, "$TAG: Found backup in Downloads, restoring...")
            return restoreFromJson(downloadsFile.readText())
        }

        // Fallback: private app directory
        val privateFile = File(getPrivateBackupDir(context), BACKUP_FILENAME)
        if (privateFile.exists()) {
            Log.d(TAG, "$TAG: Found backup in private dir, restoring...")
            return restoreFromJson(privateFile.readText())
        }

        Log.w(TAG, "$TAG: Restore failed — no backup file found in Downloads or private dir.")
        return false
    }

    /**
     * Searches the public Downloads folder for the backup file.
     * Returns a temp file with the content, or null if not found.
     */
    private fun findBackupInDownloads(context: Context): File? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val cursor = resolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Downloads._ID, MediaStore.Downloads.DISPLAY_NAME),
                    "${MediaStore.Downloads.DISPLAY_NAME} = ?",
                    arrayOf(BACKUP_FILENAME),
                    "${MediaStore.Downloads.DATE_MODIFIED} DESC"
                ) ?: return null

                cursor.use { c ->
                    if (!c.moveToFirst()) return null
                    val id = c.getLong(c.getColumnIndexOrThrow(MediaStore.Downloads._ID))
                    val uri = android.net.Uri.withAppendedPath(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, id.toString()
                    )
                    // Copy to temp file for reading
                    val tempFile = File(context.cacheDir, "restore_tmp.json")
                    resolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (tempFile.length() > 0) tempFile else null
                }
            } else {
                val downloadsDir = getPublicDownloadsDir() ?: return null
                val file = File(downloadsDir, BACKUP_FILENAME)
                if (file.exists()) file else null
            }
        } catch (e: Exception) {
            Log.e(TAG, "$TAG: Failed to read backup from Downloads: ${e.message}", e)
            null
        }
    }

    private suspend fun restoreFromJson(jsonText: String): Boolean {
        return try {
            val root = JSONObject(jsonText)
            val version = root.optInt("version", 1)
            Log.d(TAG, "$TAG: Restoring JSON Backup Version $version")

            // 1. Restore User Profile
            if (root.has("userProfile")) {
                val profileObj = root.getJSONObject("userProfile")
                val profile = UserProfile(
                    name = profileObj.getString("name"),
                    createdAt = profileObj.getLong("createdAt"),
                    tonePreference = profileObj.optString("tonePreference", "warm"),
                    sessionCount = profileObj.optInt("sessionCount", 0),
                    activeModelId = profileObj.optString("activeModelId", ""),
                    moodStreak = profileObj.optInt("moodStreak", 0),
                    lastSessionAt = profileObj.optLong("lastSessionAt", 0L),
                    age = if (profileObj.isNull("age")) null else profileObj.getInt("age"),
                    gender = if (profileObj.isNull("gender")) null else profileObj.getString("gender"),
                    goals = profileObj.optString("goals", ""),
                    conditions = profileObj.optString("conditions", ""),
                    therapyStyle = profileObj.optString("therapyStyle", "supportive"),
                    connectedWearable = if (profileObj.isNull("connectedWearable")) null else profileObj.getString("connectedWearable")
                )
                userProfileDaoProvider.get().insert(profile)
            }

            // 2. Restore Chat Sessions
            val sessionsArray = root.optJSONArray("chatSessions")
            if (sessionsArray != null) {
                val chatSessionDao = chatSessionDaoProvider.get()
                for (i in 0 until sessionsArray.length()) {
                    val sessObj = sessionsArray.getJSONObject(i)
                    val session = ChatSession(
                        id = sessObj.getString("id"),
                        startTime = sessObj.getLong("startTime"),
                        endTime = if (sessObj.isNull("endTime")) null else sessObj.getLong("endTime"),
                        summaryText = if (sessObj.isNull("summaryText")) null else sessObj.getString("summaryText"),
                        dominantMood = if (sessObj.isNull("dominantMood")) null else sessObj.getString("dominantMood"),
                        messageCount = sessObj.optInt("messageCount", 0),
                        isTrashed = sessObj.optBoolean("isTrashed", false)
                    )
                    chatSessionDao.insert(session)
                }
            }

            // 3. Restore Chat Messages
            val messagesArray = root.optJSONArray("chatMessages")
            if (messagesArray != null) {
                val chatMessageDao = chatMessageDaoProvider.get()
                for (i in 0 until messagesArray.length()) {
                    val msgObj = messagesArray.getJSONObject(i)
                    val msg = ChatMessage(
                        id = msgObj.getString("id"),
                        sessionId = msgObj.getString("sessionId"),
                        role = msgObj.getString("role"),
                        content = msgObj.getString("content"),
                        timestamp = msgObj.getLong("timestamp"),
                        isSavedQuote = msgObj.optBoolean("isSavedQuote", false)
                    )
                    chatMessageDao.insert(msg)
                }
            }

            // 4. Restore Mood Entries
            val moodArray = root.optJSONArray("moodEntries")
            if (moodArray != null) {
                val moodEntryDao = moodEntryDaoProvider.get()
                for (i in 0 until moodArray.length()) {
                    val moodObj = moodArray.getJSONObject(i)
                    val mood = MoodEntry(
                        id = moodObj.getString("id"),
                        timestamp = moodObj.getLong("timestamp"),
                        score = moodObj.getInt("score"),
                        emotion = moodObj.getString("emotion"),
                        note = if (moodObj.isNull("note")) null else moodObj.getString("note")
                    )
                    moodEntryDao.insert(mood)
                }
            }

            // 5. Restore Journal Entries
            val journalArray = root.optJSONArray("journalEntries")
            if (journalArray != null) {
                val journalEntryDao = journalEntryDaoProvider.get()
                for (i in 0 until journalArray.length()) {
                    val journalObj = journalArray.getJSONObject(i)
                    val journal = JournalEntry(
                        id = journalObj.getString("id"),
                        timestamp = journalObj.getLong("timestamp"),
                        content = journalObj.getString("content"),
                        moodScore = if (journalObj.isNull("moodScore")) null else journalObj.getInt("moodScore"),
                        aiInsight = if (journalObj.isNull("aiInsight")) null else journalObj.getString("aiInsight")
                    )
                    journalEntryDao.insert(journal)

                    // Insert matching FTS row
                    val rowId = journalEntryDao.getRowId(journal.id)
                    if (rowId != null) {
                        val fts = JournalEntryFts(
                            rowId = rowId,
                            entryId = journal.id,
                            content = journal.content,
                            aiInsight = journal.aiInsight ?: ""
                        )
                        journalEntryDao.insertFts(fts)
                    }
                }
            }

            // 6. Restore Wearable Snapshots
            val snapshotsArray = root.optJSONArray("wearableSnapshots")
            if (snapshotsArray != null) {
                val wearableSnapshotDao = wearableSnapshotDaoProvider.get()
                for (i in 0 until snapshotsArray.length()) {
                    val snapObj = snapshotsArray.getJSONObject(i)
                    val snap = WearableSnapshot(
                        id = snapObj.getString("id"),
                        sessionId = if (snapObj.isNull("sessionId")) null else snapObj.getString("sessionId"),
                        timestamp = snapObj.getLong("timestamp"),
                        heartRateBpm = if (snapObj.isNull("heartRateBpm")) null else snapObj.getInt("heartRateBpm"),
                        hrvRmssd = if (snapObj.isNull("hrvRmssd")) null else snapObj.getDouble("hrvRmssd").toFloat(),
                        stressScore = if (snapObj.isNull("stressScore")) null else snapObj.getInt("stressScore"),
                        spO2 = if (snapObj.isNull("spO2")) null else snapObj.getDouble("spO2").toFloat(),
                        sleepQualityLastNight = if (snapObj.isNull("sleepQualityLastNight")) null else snapObj.getDouble("sleepQualityLastNight").toFloat()
                    )
                    wearableSnapshotDao.insert(snap)
                }
            }

            Log.d(TAG, "$TAG: Database JSON import completed successfully!")
            true
        } catch (e: Exception) {
            Log.e(TAG, "$TAG: Failed to restore backup from JSON: ${e.message}", e)
            false
        }
    }

    // ── Reset ─────────────────────────────────────────────────────────────────

    fun resetDatabase(context: Context, keyManager: DatabaseKeyManager) {
        val dbFile = context.getDatabasePath("neurogenai.db")

        try {
            if (dbFile.exists()) dbFile.delete()
            val walFile = File(dbFile.path + "-wal")
            if (walFile.exists()) walFile.delete()
            val shmFile = File(dbFile.path + "-shm")
            if (shmFile.exists()) shmFile.delete()

            // Reset keystore database key so a fresh key is generated
            val preferences = context.getSharedPreferences("neurogen_secure_storage", Context.MODE_PRIVATE)
            preferences.edit().remove("encrypted_database_key").apply()

            Log.d(TAG, "$TAG: dbResetPerformed - Database files deleted and keys reset.")
        } catch (e: Exception) {
            Log.e(TAG, "$TAG: Failed to reset database: ${e.message}")
        }
    }
}
