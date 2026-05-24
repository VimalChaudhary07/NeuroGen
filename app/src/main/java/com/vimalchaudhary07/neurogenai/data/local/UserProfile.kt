package com.vimalchaudhary07.neurogenai.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey val id: String = SINGLE_USER_ID,
    val displayName: String? = null,
    val pronouns: String? = null,
    val ageRange: String? = null,
    val activeModelId: String? = null,
    val onboardingCompleted: Boolean = false,
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val updatedAtEpochMillis: Long = System.currentTimeMillis(),
) {
    companion object {
        const val SINGLE_USER_ID = "single_user"
    }
}
