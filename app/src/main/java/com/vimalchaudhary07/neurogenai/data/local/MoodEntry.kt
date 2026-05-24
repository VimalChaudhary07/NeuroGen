package com.vimalchaudhary07.neurogenai.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "mood_entries",
    foreignKeys = [
        ForeignKey(
            entity = ChatSession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("sessionId"), Index("createdAtEpochMillis")],
)
data class MoodEntry(
    @PrimaryKey val id: String,
    val moodScore: Int,
    val note: String? = null,
    val sessionId: String? = null,
    val heartRateBpm: Int? = null,
    val hrvRmssdMs: Double? = null,
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
)
