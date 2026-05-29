package com.vimalchaudhary07.neurogenai.data.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.vimalchaudhary07.neurogenai.data.room.entity.UserProfile
import kotlinx.coroutines.flow.Flow

@Dao
abstract class UserProfileDao {
    // IGNORE: if a profile already exists (e.g. restored from backup) do NOT overwrite it.
    // The public insert() wrapper enforces SINGLE_USER_ID so this is always a single row.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertInternal(profile: UserProfile)

    @Update
    protected abstract suspend fun updateInternal(profile: UserProfile)

    suspend fun insert(profile: UserProfile) {
        insertInternal(profile.copy(id = UserProfile.SINGLE_USER_ID))
    }

    suspend fun update(profile: UserProfile) {
        updateInternal(profile.copy(id = UserProfile.SINGLE_USER_ID))
    }

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    abstract suspend fun getProfile(): UserProfile?

    @Query("UPDATE user_profile SET name = :name, tonePreference = :tonePreference WHERE id = 1")
    abstract suspend fun updateProfileBasics(name: String, tonePreference: String)

    @Query("UPDATE user_profile SET activeModelId = :modelId WHERE id = 1")
    abstract suspend fun updateActiveModel(modelId: String)

    @Query("UPDATE user_profile SET sessionCount = sessionCount + 1, lastSessionAt = :endedAt WHERE id = 1")
    abstract suspend fun incrementSessionCount(endedAt: Long)

    @Query("UPDATE user_profile SET moodStreak = :streak WHERE id = 1")
    abstract suspend fun updateMoodStreak(streak: Int)

    @Query("UPDATE user_profile SET age = :age, gender = :gender, goals = :goals, conditions = :conditions, therapyStyle = :therapyStyle WHERE id = 1")
    abstract suspend fun updateDetailedProfile(age: Int?, gender: String?, goals: String, conditions: String, therapyStyle: String)

    @Query("UPDATE user_profile SET connectedWearable = :wearable WHERE id = 1")
    abstract suspend fun updateConnectedWearable(wearable: String?)

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    abstract fun observeProfile(): Flow<UserProfile?>
}
