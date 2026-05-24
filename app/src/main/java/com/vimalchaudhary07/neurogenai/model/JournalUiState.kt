package com.vimalchaudhary07.neurogenai.model

data class JournalUiState(
    val entries: List<JournalEntryUi> = emptyList(),
    val filteredEntries: List<JournalEntryUi> = entries,
    val selectedEntry: JournalEntryUi? = null,
    val draftContent: String = "",
    val searchQuery: String = "",
    val isSaving: Boolean = false,
    val isSearching: Boolean = false,
    val errorMessage: String? = null,
)

data class JournalEntryUi(
    val id: String,
    val timestamp: Long,
    val content: String,
    val moodScore: Int? = null,
    val aiInsight: String? = null,
)
