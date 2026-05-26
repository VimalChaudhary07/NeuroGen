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
    val age: Int? = null,
    val gender: String? = null,          // "male"|"female"|"non_binary"|"prefer_not_to_say"
    val goals: String = "",              // pipe-separated: "anxiety|stress|sleep"
    val conditions: String = "",         // pipe-separated: "anxiety_disorder|depression"
    val therapyStyle: String = "supportive", // "supportive"|"cbt"|"dbt"|"mindfulness"
    val connectedWearable: String? = null,   // "health_connect"|"samsung"|"xiaomi"|etc.
) {
    companion object {
        const val SINGLE_USER_ID = 1
    }
}
