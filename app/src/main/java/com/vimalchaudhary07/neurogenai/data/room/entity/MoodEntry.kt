package com.vimalchaudhary07.neurogenai.data.room.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "mood_entry",
    indices = [Index("timestamp")],
)
data class MoodEntry(
    @PrimaryKey val id: String,
    val timestamp: Long,
    val score: Int,
    val emotion: String,
    val note: String? = null,
)
