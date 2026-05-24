package com.vimalchaudhary07.neurogenai.data.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.vimalchaudhary07.neurogenai.data.room.entity.UserProfile

@Dao
abstract class UserProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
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
}
