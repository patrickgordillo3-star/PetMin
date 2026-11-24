package com.tecsup.petmin.data

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "feeding_schedules")
data class FeedingScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Minutes since midnight in local time. */
    val timeMinutes: Int,
    val amountGrams: Int?,
    @ColumnInfo(defaultValue = "1") val isActive: Boolean = true,
    val petId: Int? = null,
    @ColumnInfo(defaultValue = "30") val notificationLeadMinutes: Int = 30,
    @ColumnInfo(defaultValue = "0") val createdAtEpochMillis: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val updatedAtEpochMillis: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "'Comida'") val name: String = "Comida",
    @ColumnInfo(defaultValue = "127") val daysOfWeekMask: Int = DayOfWeekMask.ALL_DAYS,
    val startDateEpochDay: Long? = null,
    val endDateEpochDay: Long? = null,
    @ColumnInfo(defaultValue = "0") val isOneTime: Boolean = false,
    val portionLevel: Int? = null
)

/** ISO weekdays: Monday=1 through Sunday=7, stored as a compact bit mask. */
object DayOfWeekMask {
    const val ALL_DAYS = 0b1111111
    fun fromDays(days: Set<Int>): Int = days.filter { it in 1..7 }.fold(0) { mask, day -> mask or (1 shl (day - 1)) }
    fun toDays(mask: Int): Set<Int> = (1..7).filterTo(linkedSetOf()) { mask and (1 shl (it - 1)) != 0 }
    fun contains(mask: Int, isoDay: Int): Boolean = isoDay in 1..7 && mask and (1 shl (isoDay - 1)) != 0
}
