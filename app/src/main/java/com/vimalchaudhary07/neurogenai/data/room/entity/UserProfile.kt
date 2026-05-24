package com.vimalchaudhary07.neurogenai.data.room.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = SINGLE_USER_ID,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val tonePreference: String = "warm",
    val sessionCount: Int = 0,
    val activeModelId: String = "",
    val moodStreak: Int = 0,
    val lastSessionAt: Long = 0L,
) {
    companion object {
        const val SINGLE_USER_ID = 1
    }
}
