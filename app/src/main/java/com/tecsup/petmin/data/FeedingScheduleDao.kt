package com.tecsup.petmin.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FeedingScheduleDao {
    @Query("SELECT * FROM feeding_schedules ORDER BY timeMinutes ASC")
    fun observeSchedules(): Flow<List<FeedingScheduleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(schedule: FeedingScheduleEntity)

    @Delete
    suspend fun delete(schedule: FeedingScheduleEntity)
}
