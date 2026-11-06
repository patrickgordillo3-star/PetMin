package com.tecsup.petmin.data

import androidx.room.Dao
import androidx.room.Query

/** Reserva atómica persistente antes de publicar; no requiere cambiar el esquema. */
@Dao
interface MealServoDao {
    @Query("UPDATE feeding_occurrences SET feedingStatus = 'SERVO_REQUESTED', updatedAtEpochMillis = :now WHERE occurrenceId = :id AND feedingStatus = 'PLANNED' AND missionStatus = 'COMPLETED' AND correctAnswers = 5 AND questionCount = 5")
    suspend fun claim(id: String, now: Long): Int

    @Query("UPDATE feeding_occurrences SET feedingStatus = :status, updatedAtEpochMillis = :now WHERE occurrenceId = :id AND feedingStatus = 'SERVO_REQUESTED'")
    suspend fun finish(id: String, status: String, now: Long)
}
