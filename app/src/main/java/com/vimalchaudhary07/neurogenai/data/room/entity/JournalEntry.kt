package com.vimalchaudhary07.neurogenai.data.room.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "journal_entry",
    indices = [Index("timestamp")],
)
data class JournalEntry(
    @PrimaryKey val id: String,
    val timestamp: Long,
    val content: String,
    val moodScore: Int? = null,
    val aiInsight: String? = null,
)
