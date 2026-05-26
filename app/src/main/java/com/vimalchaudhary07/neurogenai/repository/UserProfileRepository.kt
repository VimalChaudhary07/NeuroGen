package com.vimalchaudhary07.neurogenai.repository

import com.vimalchaudhary07.neurogenai.data.room.dao.UserProfileDao
import com.vimalchaudhary07.neurogenai.data.room.entity.UserProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class UserProfileRepository @Inject constructor(
    private val userProfileDao: UserProfileDao,
) {
    suspend fun getOrCreateProfile(): UserProfile {
        return userProfileDao.getProfile() ?: UserProfile(name = DEFAULT_NAME).also { profile ->
            userProfileDao.insert(profile)
        }
    }

    suspend fun updateProfileBasics(name: String, tonePreference: String) {
        getOrCreateProfile()
        userProfileDao.updateProfileBasics(name = name.trim().ifBlank { DEFAULT_NAME }, tonePreference = tonePreference)
    }

    suspend fun setActiveModel(modelId: String) {
        getOrCreateProfile()
        userProfileDao.updateActiveModel(modelId)
    }

    suspend fun recordSessionEnded(endedAt: Long = System.currentTimeMillis()) {
        getOrCreateProfile()
        userProfileDao.incrementSessionCount(endedAt)
    }

    suspend fun updateMoodStreak(streak: Int) {
        getOrCreateProfile()
        userProfileDao.updateMoodStreak(streak)
    }

    fun formatFirstSessionDate(profile: UserProfile): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(profile.createdAt))
    }

    fun observeProfile(): Flow<UserProfile?> = userProfileDao.observeProfile()

    suspend fun updateDetailedProfile(
        age: Int?,
        gender: String?,
        goals: List<String>,
        conditions: List<String>,
        therapyStyle: String,
    ) {
        getOrCreateProfile()
        userProfileDao.updateDetailedProfile(
            age = age,
            gender = gender,
            goals = goals.joinToString("|"),
            conditions = conditions.joinToString("|"),
            therapyStyle = therapyStyle,
        )
    }

    suspend fun updateConnectedWearable(wearableId: String?) {
        getOrCreateProfile()
        userProfileDao.updateConnectedWearable(wearableId)
    }

    private companion object {
        const val DEFAULT_NAME = "there"
    }
}
