package com.tecsup.petmin.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Snapshot of a single planned meal and its associated educational mission. */
@Entity(tableName = "feeding_occurrences", indices = [Index(value = ["scheduleId", "scheduledAtEpochMillis"], unique = true)])
data class FeedingOccurrenceEntity(
    @PrimaryKey val occurrenceId: String,
    val scheduleId: Long,
    val scheduledAtEpochMillis: Long,
    val amountGrams: Int?,
    val feedingStatus: String = "PLANNED",
    val missionStatus: String = "PENDING",
    val questionCount: Int = 5,
    val correctAnswers: Int = 0,
    val completedAtEpochMillis: Long? = null,
    val pointsAwarded: Int = 0,
    val updatedAtEpochMillis: Long = System.currentTimeMillis(),
    val portionLevel: Int? = null,
    val questionsSnapshot: String? = null
) {
    companion object {
        /** One identity per routine and local calendar date, even if an alarm is delivered twice. */
        fun idFor(
            scheduleId: Long,
            scheduledAtEpochMillis: Long,
            timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()
        ): String {
            val date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).apply { this.timeZone = timeZone }
                .format(java.util.Date(scheduledAtEpochMillis))
            return "${scheduleId}_$date"
        }
    }
}
