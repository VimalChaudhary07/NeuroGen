package com.vimalchaudhary07.neurogenai.repository

import com.vimalchaudhary07.neurogenai.data.room.dao.JournalEntryDao
import com.vimalchaudhary07.neurogenai.data.room.entity.JournalEntry
import com.vimalchaudhary07.neurogenai.data.room.entity.JournalEntryFts
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class JournalRepository @Inject constructor(
    private val journalEntryDao: JournalEntryDao,
) {
    fun observeEntries(): Flow<List<JournalEntry>> = journalEntryDao.getAllEntries()

    fun searchEntries(query: String): Flow<List<JournalEntry>> =
        journalEntryDao.searchEntries(query.trim())

    suspend fun saveEntry(content: String, moodScore: Int?): JournalEntry {
        val cleanContent = content.trim()
        val entry = JournalEntry(
            id = UUID.randomUUID().toString(),
            timestamp = System.currentTimeMillis(),
            content = cleanContent,
            moodScore = moodScore?.coerceIn(MIN_MOOD_SCORE, MAX_MOOD_SCORE),
            aiInsight = buildLocalInsight(cleanContent, moodScore),
        )
        journalEntryDao.insert(entry)
        syncFts(entry)
        return entry
    }

    suspend fun selectEntry(entryId: String): JournalEntry? = journalEntryDao.getById(entryId)

    suspend fun deleteEntry(entryId: String) {
        journalEntryDao.deleteFtsByEntryId(entryId)
        journalEntryDao.deleteById(entryId)
    }

    private suspend fun syncFts(entry: JournalEntry) {
        val rowId = journalEntryDao.getRowId(entry.id) ?: return
        journalEntryDao.insertFts(
            JournalEntryFts(
                rowId = rowId,
                entryId = entry.id,
                content = entry.content,
                aiInsight = entry.aiInsight.orEmpty(),
            )
        )
    }

    private fun buildLocalInsight(content: String, moodScore: Int?): String {
        val lower = content.lowercase()
        val signals = buildList {
            if (STRESS_WORDS.any { lower.contains(it) }) add("stress")
            if (SLEEP_WORDS.any { lower.contains(it) }) add("sleep")
            if (WORK_WORDS.any { lower.contains(it) }) add("work")
            if (RELATIONSHIP_WORDS.any { lower.contains(it) }) add("relationships")
        }

        val moodText = moodScore?.let { score ->
            when (score) {
                in 1..3 -> "Mood score suggests this was a difficult moment."
                in 4..6 -> "Mood score suggests a mixed or neutral moment."
                else -> "Mood score suggests a more positive moment."
            }
        }
        val patternText = if (signals.isEmpty()) {
            "No strong recurring pattern detected yet."
        } else {
            "Detected themes: ${signals.joinToString()}."
        }
        return listOfNotNull(moodText, patternText).joinToString(separator = " ")
    }

    private companion object {
        const val MIN_MOOD_SCORE = 1
        const val MAX_MOOD_SCORE = 10
        val STRESS_WORDS = listOf("stress", "anxious", "anxiety", "overwhelmed", "panic")
        val SLEEP_WORDS = listOf("sleep", "tired", "insomnia", "restless", "exhausted")
        val WORK_WORDS = listOf("work", "deadline", "meeting", "office", "manager")
        val RELATIONSHIP_WORDS = listOf("friend", "family", "partner", "relationship", "alone")
    }
}
