package com.tecsup.petmin.data

import kotlinx.coroutines.flow.Flow

class FeedingMissionRepository(private val dao: FeedingOccurrenceDao) {
    fun observeTotalPoints(): Flow<Int> = dao.observeTotalPoints()
    fun observeCompletedCount(): Flow<Int> = dao.observeCompletedCount()
    fun observeCompletedMissions(): Flow<List<FeedingOccurrenceEntity>> = dao.observeCompletedMissions()
    fun observeAllOccurrences(): Flow<List<FeedingOccurrenceEntity>> = dao.observeAll()
    suspend fun getOccurrence(occurrenceId: String): FeedingOccurrenceEntity? = dao.get(occurrenceId)

    suspend fun ensureOccurrence(occurrence: FeedingOccurrenceEntity): FeedingOccurrenceEntity {
        dao.insertIfAbsent(occurrence)
        return dao.get(occurrence.occurrenceId) ?: occurrence
    }

    suspend fun startMission(occurrence: FeedingOccurrenceEntity): FeedingOccurrenceEntity {
        val current = ensureOccurrence(occurrence)
        if (current.missionStatus == "PENDING") {
            val inProgress = current.copy(missionStatus = "IN_PROGRESS", updatedAtEpochMillis = System.currentTimeMillis())
            dao.upsert(inProgress)
            return inProgress
        }
        return current
    }

    /** Returns true only for the first successful completion; repeated submits never add points. */
    suspend fun completeMission(occurrenceId: String, correctAnswers: Int, completedAt: Long = System.currentTimeMillis()): Boolean {
        if (correctAnswers < 5) return false
        val current = dao.get(occurrenceId) ?: return false
        if (current.missionStatus == "COMPLETED") return false
        return dao.completeMission(occurrenceId, correctAnswers, completedAt, MISSION_POINTS) == 1
    }

    suspend fun recordCorrectAnswer(occurrenceId: String, correctAnswers: Int): Boolean {
        if (correctAnswers !in 1..5) return false
        return dao.recordCorrectAnswer(occurrenceId, correctAnswers, System.currentTimeMillis()) == 1
    }

    companion object { const val MISSION_POINTS = 10 }
}
