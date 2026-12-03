package com.tecsup.petmin.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedingMissionRepositoryTest {
    @Test fun firstCompletionAwardsTenPointsAndRepeatedCompletionAwardsNone() = runTest {
        val dao = InMemoryFeedingOccurrenceDao()
        val repository = FeedingMissionRepository(dao)
        val occurrence = FeedingOccurrenceEntity("12_1000", 12, 1000L, portionLevel = 45)
        repository.startMission(occurrence)

        assertFalse(repository.completeMission(occurrence.occurrenceId, correctAnswers = 4, completedAt = 2000L))
        assertTrue(repository.completeMission(occurrence.occurrenceId, correctAnswers = 5, completedAt = 3000L))
        assertFalse(repository.completeMission(occurrence.occurrenceId, correctAnswers = 5, completedAt = 4000L))

        assertEquals(FeedingMissionRepository.MISSION_POINTS, dao.observeTotalPoints().firstValue())
        assertEquals(1, dao.observeCompletedCount().firstValue())
        assertEquals(3000L, dao.rows.value.single().completedAtEpochMillis)
    }

    @Test fun missionProgressAndCompletionPersistInTheOccurrenceRow() = runTest {
        val dao = InMemoryFeedingOccurrenceDao()
        val repository = FeedingMissionRepository(dao)
        val started = repository.startMission(FeedingOccurrenceEntity("7_900", 7, 900L, portionLevel = 35))

        assertEquals("IN_PROGRESS", started.missionStatus)
        assertTrue(repository.recordCorrectAnswer(started.occurrenceId, 2))
        assertEquals(2, dao.get(started.occurrenceId)?.correctAnswers)
        repository.completeMission(started.occurrenceId, 5, 1000L)
        assertEquals("COMPLETED", dao.get(started.occurrenceId)?.missionStatus)
    }

    @Test fun sameRoutineOnDifferentDatesCreatesIndependentMissionsAndPoints() = runTest {
        val dao = InMemoryFeedingOccurrenceDao()
        val repository = FeedingMissionRepository(dao)
        val mondayAt = 10_000L
        val tuesdayAt = mondayAt + 24 * 60 * 60 * 1000L
        val mondayId = FeedingOccurrenceEntity.idFor(3, mondayAt)
        val tuesdayId = FeedingOccurrenceEntity.idFor(3, tuesdayAt)
        repository.startMission(FeedingOccurrenceEntity(mondayId, 3, mondayAt, portionLevel = 40))
        repository.startMission(FeedingOccurrenceEntity(tuesdayId, 3, tuesdayAt, portionLevel = 40))

        assertTrue(repository.completeMission(mondayId, 5, 11_000L))
        assertTrue(repository.completeMission(tuesdayId, 5, 21_000L))
        assertFalse(repository.completeMission(mondayId, 5, 22_000L))

        assertEquals(2, dao.observeCompletedCount().firstValue())
        assertEquals(20, dao.observeTotalPoints().firstValue())
    }

    private class InMemoryFeedingOccurrenceDao : FeedingOccurrenceDao {
        val rows = MutableStateFlow<List<FeedingOccurrenceEntity>>(emptyList())
        override suspend fun get(occurrenceId: String) = rows.value.firstOrNull { it.occurrenceId == occurrenceId }
        override fun observeAll(): Flow<List<FeedingOccurrenceEntity>> = rows
        override fun observeCompletedMissions(): Flow<List<FeedingOccurrenceEntity>> = rows.map { list -> list.filter { it.missionStatus == "COMPLETED" } }
        override fun observeTotalPoints(): Flow<Int> = rows.map { list -> list.filter { it.missionStatus == "COMPLETED" }.sumOf { it.pointsAwarded } }
        override fun observeCompletedCount(): Flow<Int> = rows.map { list -> list.count { it.missionStatus == "COMPLETED" } }
        override suspend fun insertIfAbsent(occurrence: FeedingOccurrenceEntity): Long {
            if (get(occurrence.occurrenceId) != null) return -1L
            rows.value = rows.value + occurrence
            return 1L
        }
        override suspend fun upsert(occurrence: FeedingOccurrenceEntity) {
            rows.value = rows.value.filterNot { it.occurrenceId == occurrence.occurrenceId } + occurrence
        }
        override suspend fun startIfPending(id: String, now: Long): Int {
            val current = get(id) ?: return 0
            if (current.missionStatus != "PENDING") return 0
            upsert(current.copy(missionStatus = "IN_PROGRESS", updatedAtEpochMillis = now))
            return 1
        }
        override suspend fun replaceQuestions(id: String, expected: String?, snapshot: String, now: Long): Int {
            val current = get(id) ?: return 0
            if (current.missionStatus == "COMPLETED" || current.questionsSnapshot != expected) return 0
            upsert(current.copy(questionsSnapshot = snapshot, correctAnswers = 0, updatedAtEpochMillis = now))
            return 1
        }
        override suspend fun completeMission(occurrenceId: String, correctAnswers: Int, completedAt: Long, points: Int): Int {
            val current = get(occurrenceId) ?: return 0
            if (current.missionStatus == "COMPLETED") return 0
            upsert(current.copy(missionStatus = "COMPLETED", correctAnswers = correctAnswers, completedAtEpochMillis = completedAt, pointsAwarded = points))
            return 1
        }
        override suspend fun recordCorrectAnswer(occurrenceId: String, correctAnswers: Int, updatedAt: Long): Int {
            val current = get(occurrenceId) ?: return 0
            if (current.missionStatus == "COMPLETED") return 0
            upsert(current.copy(correctAnswers = correctAnswers, updatedAtEpochMillis = updatedAt))
            return 1
        }
    }

    private suspend fun <T> Flow<T>.firstValue(): T = first()
}
