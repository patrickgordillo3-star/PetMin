package com.tecsup.petmin.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FeedingOccurrenceDao {
    @Query("SELECT * FROM feeding_occurrences WHERE occurrenceId = :occurrenceId LIMIT 1")
    suspend fun get(occurrenceId: String): FeedingOccurrenceEntity?

    @Query("SELECT * FROM feeding_occurrences ORDER BY scheduledAtEpochMillis DESC")
    fun observeAll(): Flow<List<FeedingOccurrenceEntity>>

    @Query("SELECT * FROM feeding_occurrences WHERE missionStatus = 'COMPLETED' ORDER BY completedAtEpochMillis DESC")
    fun observeCompletedMissions(): Flow<List<FeedingOccurrenceEntity>>

    @Query("SELECT COALESCE(SUM(pointsAwarded), 0) FROM feeding_occurrences WHERE missionStatus = 'COMPLETED'")
    fun observeTotalPoints(): Flow<Int>

    @Query("SELECT COUNT(*) FROM feeding_occurrences WHERE missionStatus = 'COMPLETED'")
    fun observeCompletedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(occurrence: FeedingOccurrenceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(occurrence: FeedingOccurrenceEntity)

    @Query("UPDATE feeding_occurrences SET missionStatus = 'IN_PROGRESS', updatedAtEpochMillis = :now WHERE occurrenceId = :id AND missionStatus = 'PENDING'")
    suspend fun startIfPending(id: String, now: Long): Int

    @Query("UPDATE feeding_occurrences SET questionsSnapshot = :snapshot, correctAnswers = 0, updatedAtEpochMillis = :now WHERE occurrenceId = :id AND missionStatus != 'COMPLETED' AND ((questionsSnapshot IS NULL AND :expected IS NULL) OR questionsSnapshot = :expected)")
    suspend fun replaceQuestions(id: String, expected: String?, snapshot: String, now: Long): Int

    @Query("UPDATE feeding_occurrences SET missionStatus = 'COMPLETED', correctAnswers = :correctAnswers, completedAtEpochMillis = :completedAt, pointsAwarded = CASE WHEN missionStatus = 'COMPLETED' THEN pointsAwarded ELSE :points END, updatedAtEpochMillis = :completedAt WHERE occurrenceId = :occurrenceId AND missionStatus != 'COMPLETED'")
    suspend fun completeMission(occurrenceId: String, correctAnswers: Int, completedAt: Long, points: Int): Int

    @Query("UPDATE feeding_occurrences SET correctAnswers = :correctAnswers, updatedAtEpochMillis = :updatedAt WHERE occurrenceId = :occurrenceId AND missionStatus != 'COMPLETED' AND correctAnswers < :correctAnswers")
    suspend fun recordCorrectAnswer(occurrenceId: String, correctAnswers: Int, updatedAt: Long): Int
}
