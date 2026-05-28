package com.vimalchaudhary07.neurogenai.repository

import com.vimalchaudhary07.neurogenai.data.room.DatabaseManager
import com.vimalchaudhary07.neurogenai.data.room.dao.UserProfileDao
import com.vimalchaudhary07.neurogenai.data.room.entity.UserProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll

@Singleton
class UserProfileRepository @Inject constructor(
    private val userProfileDaoProvider: Provider<UserProfileDao>,
    private val databaseManager: DatabaseManager,
) {
    private val userProfileDao: UserProfileDao
        get() = userProfileDaoProvider.get()

    suspend fun getOrCreateProfile(): UserProfile {
        databaseManager.awaitInitialized()
        return userProfileDao.getProfile() ?: UserProfile(name = DEFAULT_NAME).also { profile ->
            userProfileDao.insert(profile)
        }
    }

    suspend fun updateProfileBasics(name: String, tonePreference: String) {
        databaseManager.awaitInitialized()
        getOrCreateProfile()
        userProfileDao.updateProfileBasics(name = name.trim().ifBlank { DEFAULT_NAME }, tonePreference = tonePreference)
    }

    suspend fun setActiveModel(modelId: String) {
        databaseManager.awaitInitialized()
        getOrCreateProfile()
        userProfileDao.updateActiveModel(modelId)
    }

    suspend fun recordSessionEnded(endedAt: Long = System.currentTimeMillis()) {
        databaseManager.awaitInitialized()
        getOrCreateProfile()
        userProfileDao.incrementSessionCount(endedAt)
    }

    suspend fun updateMoodStreak(streak: Int) {
        databaseManager.awaitInitialized()
        getOrCreateProfile()
        userProfileDao.updateMoodStreak(streak)
    }

    fun formatFirstSessionDate(profile: UserProfile): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(profile.createdAt))
    }

    fun observeProfile(): Flow<UserProfile?> = flow {
        databaseManager.awaitInitialized()
        emitAll(userProfileDao.observeProfile())
    }

    suspend fun updateDetailedProfile(
        age: Int?,
        gender: String?,
        goals: List<String>,
        conditions: List<String>,
        therapyStyle: String,
    ) {
        databaseManager.awaitInitialized()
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
        databaseManager.awaitInitialized()
        getOrCreateProfile()
        userProfileDao.updateConnectedWearable(wearableId)
    }

    private companion object {
        const val DEFAULT_NAME = "there"
    }
}
