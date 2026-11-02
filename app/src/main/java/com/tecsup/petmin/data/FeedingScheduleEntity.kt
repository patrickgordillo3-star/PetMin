package com.tecsup.petmin.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "feeding_schedules")
data class FeedingScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Minutes since midnight in local time. */
    val timeMinutes: Int,
    val amountGrams: Int
)
