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

    @Query("SELECT * FROM feeding_schedules WHERE id = :scheduleId LIMIT 1")
    suspend fun getById(scheduleId: Long): FeedingScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(schedule: FeedingScheduleEntity): Long

    @Delete
    suspend fun delete(schedule: FeedingScheduleEntity)

    @Query("UPDATE feeding_schedules SET isActive = :active, updatedAtEpochMillis = :updatedAt WHERE id = :scheduleId")
    suspend fun setActive(scheduleId: Long, active: Boolean, updatedAt: Long)
}
