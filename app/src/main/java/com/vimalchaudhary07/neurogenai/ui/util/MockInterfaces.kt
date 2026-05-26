package com.vimalchaudhary07.neurogenai.ui.util

import com.vimalchaudhary07.neurogenai.interfaces.IJournalViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IMoodViewModel
import com.vimalchaudhary07.neurogenai.model.JournalEntryUi
import com.vimalchaudhary07.neurogenai.model.JournalUiState
import com.vimalchaudhary07.neurogenai.model.MoodEntryUi
import com.vimalchaudhary07.neurogenai.model.MoodUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class MockMoodViewModel : IMoodViewModel {
    private val _uiState = MutableStateFlow(
        MoodUiState(
            moodStreak = 7,
            weeklyInsight = "Your mood remains calm and balanced. NeuroGen noticed a slight heart rate decrease during breathing sessions, correlating with improved relaxation scores on Wednesday and Friday.",
            weeklyScores = listOf(7f, 6f, 8f, 5f, 9f, 8f, 7f),
            monthlyHeatmap = listOf(
                0, 5, 6, 8, 7, 0, 9,
                8, 0, 7, 6, 5, 8, 0,
                7, 8, 9, 6, 7, 5, 8,
                0, 8, 7, 6, 8, 9, 7,
                8, 7, 0, 0, 0, 0, 0
            )
        )
    )
    override val uiState: StateFlow<MoodUiState> = _uiState.asStateFlow()

    override fun loadMoodEntries() {}

    override fun logMood(score: Int, emotions: List<String>, note: String?) {
        val currentScores = _uiState.value.weeklyScores.toMutableList()
        if (currentScores.isNotEmpty()) {
            currentScores[currentScores.size - 1] = score.toFloat()
        }
        _uiState.value = _uiState.value.copy(
            weeklyScores = currentScores,
            moodStreak = _uiState.value.moodStreak + 1
        )
    }
}

class MockJournalViewModel : IJournalViewModel {
    private val mockEntries = listOf(
        JournalEntryUi(
            id = "1",
            timestamp = System.currentTimeMillis() - 1000 * 60 * 60 * 2, // 2 hours ago
            content = "I had a great session today and finally spoke about my stress at work. It feels like a massive weight has been lifted. The breathing exercises helped a lot.",
            moodScore = 8,
            aiInsight = "NeuroGen noticed positive reframing around work stress. Your relaxation score was high."
        ),
        JournalEntryUi(
            id = "2",
            timestamp = System.currentTimeMillis() - 1000 * 60 * 60 * 26, // yesterday
            content = "Deadlines are closing in. Feeling a bit anxious about the project presentation. Need to pace myself.",
            moodScore = 4,
            aiInsight = "Deadline anxiety identified. Consider breaking down tasks into hourly blocks."
        ),
        JournalEntryUi(
            id = "3",
            timestamp = System.currentTimeMillis() - 1000 * 60 * 60 * 50, // 2 days ago
            content = "Went for a long walk in the morning. The quiet really helps clear my mind. Feeling steady and relaxed.",
            moodScore = 9,
            aiInsight = "Nature walks correlate with high calm scores. Recommend scheduling another walk."
        )
    )

    private val _uiState = MutableStateFlow(
        JournalUiState(
            entries = mockEntries,
            filteredEntries = mockEntries
        )
    )
    override val uiState: StateFlow<JournalUiState> = _uiState.asStateFlow()

    override fun loadEntries() {}

    override fun updateDraftContent(content: String) {
        _uiState.value = _uiState.value.copy(draftContent = content)
    }

    override fun saveEntry(content: String, moodScore: Int?) {
        val newEntry = JournalEntryUi(
            id = UUID.randomUUID().toString(),
            timestamp = System.currentTimeMillis(),
            content = content,
            moodScore = moodScore,
            aiInsight = "Entry logged offline. NeuroGen will process trends over time."
        )
        val updated = listOf(newEntry) + _uiState.value.entries
        _uiState.value = _uiState.value.copy(
            entries = updated,
            filteredEntries = updated,
            draftContent = ""
        )
    }

    override fun selectEntry(entryId: String) {
        val selected = _uiState.value.entries.firstOrNull { it.id == entryId }
        _uiState.value = _uiState.value.copy(selectedEntry = selected)
    }

    override fun searchEntries(query: String) {
        val filtered = if (query.isBlank()) {
            _uiState.value.entries
        } else {
            _uiState.value.entries.filter { it.content.contains(query, ignoreCase = true) }
        }
        _uiState.value = _uiState.value.copy(
            searchQuery = query,
            filteredEntries = filtered,
            isSearching = query.isNotBlank()
        )
    }

    override fun clearSearch() {
        _uiState.value = _uiState.value.copy(
            searchQuery = "",
            filteredEntries = _uiState.value.entries,
            isSearching = false
        )
    }
}
