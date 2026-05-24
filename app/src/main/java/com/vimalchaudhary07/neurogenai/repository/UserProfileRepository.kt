package com.vimalchaudhary07.neurogenai.repository

import com.vimalchaudhary07.neurogenai.data.room.dao.UserProfileDao
import com.vimalchaudhary07.neurogenai.data.room.entity.UserProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserProfileRepository @Inject constructor(
    private val userProfileDao: UserProfileDao,
) {
    suspend fun getOrCreateProfile(): UserProfile {
        return userProfileDao.getProfile() ?: UserProfile(name = DEFAULT_NAME).also { profile ->
            userProfileDao.insert(profile)
        }
    }

    fun formatFirstSessionDate(profile: UserProfile): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(profile.createdAt))
    }

    private companion object {
        const val DEFAULT_NAME = "there"
    }
}
