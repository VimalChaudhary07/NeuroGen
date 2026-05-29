package com.vimalchaudhary07.neurogenai.data.room

import android.content.Context
import android.util.Log
import com.vimalchaudhary07.neurogenai.data.room.dao.*
import com.vimalchaudhary07.neurogenai.data.room.entity.*
import com.vimalchaudhary07.neurogenai.security.DatabaseKeyManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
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

    /**
     * Returns the backup directory, preferring external storage so the file
     * survives an "Clear App Data" wipe.  Falls back to internal filesDir if
     * external storage is not mounted.
     */
    private fun getBackupDir(context: Context): File {
        val externalDir = context.getExternalFilesDir(null)
        val backupDir = if (externalDir != null && externalDir.exists()) {
            File(externalDir, "db_backups")
        } else {
            File(context.filesDir, "db_backups")
        }
        if (!backupDir.exists()) backupDir.mkdirs()
        return backupDir
    }

    suspend fun backupDatabase(context: Context) {
        try {
            val backupDir = getBackupDir(context)
            val backupFile = File(backupDir, "neurogenai_backup.json")
            Log.d("DB_DEBUG", "DB_DEBUG: Starting JSON Database Export...")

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

            // Write to file atomic
            val tempFile = File(backupDir, "neurogenai_backup.json.tmp")
            tempFile.writeText(root.toString(2))
            tempFile.renameTo(backupFile)

            Log.d("DB_DEBUG", "DB_DEBUG: Database JSON export completed successfully!")
        } catch (e: Exception) {
            Log.e("DB_DEBUG", "DB_DEBUG: Failed to back up database to JSON: ${e.message}", e)
        }
    }

    suspend fun restoreBackup(context: Context): Boolean {
        val backupDir = getBackupDir(context)
        val backupFile = File(backupDir, "neurogenai_backup.json")
        if (!backupFile.exists()) {
            Log.w("DB_DEBUG", "DB_DEBUG: Restore failed. JSON Backup file does not exist.")
            return false
        }

        return try {
            Log.d("DB_DEBUG", "DB_DEBUG: Starting JSON Database Import...")
            val jsonText = backupFile.readText()
            val root = JSONObject(jsonText)

            val version = root.optInt("version", 1)
            Log.d("DB_DEBUG", "DB_DEBUG: Restoring JSON Backup Version $version")

            // Restoring entries directly into active DAOs.
            // Under Room, the DAOs are dynamic delegates of DatabaseHolder, so they will insert directly
            // into the newly created database instance.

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

                    // Insert matching FTS row if FTS data can be loaded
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

            Log.d("DB_DEBUG", "DB_DEBUG: Database JSON import completed successfully!")
            true
        } catch (e: Exception) {
            Log.e("DB_DEBUG", "DB_DEBUG: Failed to restore backup from JSON: ${e.message}", e)
            false
        }
    }

    fun resetDatabase(context: Context, keyManager: DatabaseKeyManager) {
        val dbFile = context.getDatabasePath("neurogenai.db")
        
        try {
            if (dbFile.exists()) {
                dbFile.delete()
            }
            val walFile = File(dbFile.path + "-wal")
            if (walFile.exists()) walFile.delete()
            val shmFile = File(dbFile.path + "-shm")
            if (shmFile.exists()) shmFile.delete()

            // Reset keystore database key in SharedPreferences to trigger clean key recreation
            val preferences = context.getSharedPreferences("neurogen_secure_storage", Context.MODE_PRIVATE)
            preferences.edit().remove("encrypted_database_key").apply()
            
            Log.d("DB_DEBUG", "DB_DEBUG: dbResetPerformed - Database files deleted and keys reset.")
        } catch (e: Exception) {
            Log.e("DB_DEBUG", "DB_DEBUG: Failed to reset database: ${e.message}")
        }
    }
}
