package com.vimalchaudhary07.neurogenai.data.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vimalchaudhary07.neurogenai.data.room.entity.WearableSnapshot

@Dao
interface WearableSnapshotDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: WearableSnapshot)

    @Query("SELECT * FROM wearable_snapshot ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestSnapshot(): WearableSnapshot?

    @Query("SELECT * FROM wearable_snapshot")
    suspend fun getAllSnapshotsOnce(): List<WearableSnapshot>
}
