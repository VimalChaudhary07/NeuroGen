package com.vimalchaudhary07.neurogenai.data.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vimalchaudhary07.neurogenai.data.room.entity.MoodEntry

@Dao
interface MoodEntryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: MoodEntry)

    @Query("SELECT * FROM mood_entry WHERE timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    suspend fun getMoodEntriesForWeek(startTime: Long, endTime: Long): List<MoodEntry>

    @Query("SELECT * FROM mood_entry WHERE timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    suspend fun getMoodEntriesForMonth(startTime: Long, endTime: Long): List<MoodEntry>
}
