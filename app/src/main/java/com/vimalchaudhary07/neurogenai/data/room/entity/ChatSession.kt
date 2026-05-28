package com.vimalchaudhary07.neurogenai.data.room.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_session")
data class ChatSession(
    @PrimaryKey val id: String,
    val startTime: Long,
    val endTime: Long? = null,
    val summaryText: String? = null,
    val dominantMood: String? = null,
    val messageCount: Int = 0,
    val isTrashed: Boolean = false,
)
