package com.vimalchaudhary07.neurogenai.data.room.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "wearable_snapshot",
    foreignKeys = [
        ForeignKey(
            entity = ChatSession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("sessionId"), Index("timestamp")],
)
data class WearableSnapshot(
    @PrimaryKey val id: String,
    val sessionId: String? = null,
    val timestamp: Long,
    val heartRateBpm: Int? = null,
    val hrvRmssd: Float? = null,
    val stressScore: Int? = null,
    val spO2: Float? = null,
    val sleepQualityLastNight: Float? = null,
)
