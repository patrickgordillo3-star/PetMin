package com.tecsup.petmin.viewmodel

import com.tecsup.petmin.data.FeedingMissionRepository
import com.tecsup.petmin.data.FeedingOccurrenceDao
import com.tecsup.petmin.data.FeedingOccurrenceEntity
import com.tecsup.petmin.data.ollama.OllamaChatMessage
import com.tecsup.petmin.data.ollama.OllamaChatRepository
import com.tecsup.petmin.data.ollama.OllamaQuizQuestion
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LearnMissionAdvanceTest {
    @Before fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun waitsForSavedAnswerBeforeAdvancing() = runTest {
        val dao = MissionDao().apply { saveGate = CompletableDeferred() }
        val model = startMission(dao)
        answerCorrectly(model)
        advanceUntilIdle()
        assertTrue(model.uiState.value.missionSaving)
        assertEquals(0, model.uiState.value.quizQuestionIndex)
        dao.saveGate!!.complete(Unit)
        advanceUntilIdle()
        assertFalse(model.uiState.value.missionSaving)
        assertEquals(1, dao.rows.value.single().correctAnswers)
        assertEquals(1, model.uiState.value.quizQuestionIndex)
    }

    @Test fun failedSaveStopsAdvanceAndSuccessfulRetryResumesWithoutExtraScore() = runTest {
        val dao = MissionDao().apply { failSave = true }
        val model = startMission(dao)
        answerCorrectly(model)
        advanceUntilIdle()
        assertEquals(0, model.uiState.value.quizQuestionIndex)
        assertNotNull(model.uiState.value.missionSaveError)
        assertEquals(1, model.uiState.value.quizScore)
        dao.failSave = false
        model.retryMissionSave()
        advanceUntilIdle()
        assertEquals(1, model.uiState.value.quizQuestionIndex)
        assertEquals(1, model.uiState.value.quizScore)
        assertNull(model.uiState.value.missionSaveError)
        assertEquals(1L, model.uiState.value.quizAnswerSequence)
    }

    @Test fun missingDatabaseUpdateDoesNotSilentlyAdvance() = runTest {
        val dao = MissionDao().apply { ignoreSave = true }
        val model = startMission(dao)
        answerCorrectly(model)
        advanceUntilIdle()
        assertEquals(0, model.uiState.value.quizQuestionIndex)
        assertNotNull(model.uiState.value.missionSaveError)
        assertEquals(0, dao.rows.value.single().correctAnswers)
    }

    @Test fun fifthCorrectAnswerCompletesOnceAndKeepsTheResultsVisible() = runTest {
        val dao = MissionDao()
        val model = startMission(dao)
        repeat(5) { index ->
            assertEquals(index, model.uiState.value.quizQuestionIndex)
            answerCorrectly(model)
            model.submitQuizAnswer()
            advanceUntilIdle()
        }
        model.submitQuizAnswer()
        advanceUntilIdle()
        assertEquals(4, model.uiState.value.quizQuestionIndex)
        assertEquals(5, model.uiState.value.quizScore)
        assertEquals("COMPLETED", model.uiState.value.mission?.missionStatus)
        assertEquals(10, dao.rows.value.single().pointsAwarded)
        assertEquals(1, dao.completions)
        assertTrue(model.uiState.value.quizAnswered)
        // No hardware service is injected: a completed quiz must not invent a servo result.
        assertNull(model.uiState.value.servoNotice)
    }

    @Test fun restoredMissionStartsAtTheNextUnansweredQuestion() = runTest {
        val dao = MissionDao()
        val first = startMission(dao)
        answerCorrectly(first)
        advanceUntilIdle()
        val restored = startMission(dao)
        advanceUntilIdle()
        assertEquals(1, restored.uiState.value.quizQuestionIndex)
        assertEquals(1, restored.uiState.value.quizScore)
        assertFalse(restored.uiState.value.quizAnswered)
        assertEquals(0L, restored.uiState.value.quizAnswerSequence)
    }

    @Test fun failedCompletionCanBeRetriedWithoutAnsweringAgainOrDuplicatingPoints() = runTest {
        val dao = MissionDao()
        val model = startMission(dao)
        repeat(4) {
            answerCorrectly(model)
            advanceUntilIdle()
        }
        dao.failCompletion = true
        answerCorrectly(model)
        advanceUntilIdle()
        assertEquals(4, model.uiState.value.quizQuestionIndex)
        assertEquals(5, model.uiState.value.quizScore)
        assertEquals("IN_PROGRESS", model.uiState.value.mission?.missionStatus)
        assertNotNull(model.uiState.value.missionSaveError)
        assertEquals(0, dao.rows.value.single().pointsAwarded)
        dao.failCompletion = false
        model.retryMissionSave()
        advanceUntilIdle()
        model.retryMissionSave()
        advanceUntilIdle()
        assertEquals("COMPLETED", model.uiState.value.mission?.missionStatus)
        assertEquals(10, dao.rows.value.single().pointsAwarded)
        assertEquals(1, dao.completions)
        assertEquals(4, model.uiState.value.quizQuestionIndex)
    }

    private fun startMission(dao: MissionDao): LearnViewModel {
        val repository = object : OllamaChatRepository {
            override suspend fun sendConversation(messages: List<OllamaChatMessage>) = error("No chat needed")
            override suspend fun generateCareQuiz() = careQuizQuestions.map {
                OllamaQuizQuestion(it.topic, it.prompt, it.options, it.correctAnswer, it.explanation)
            }
        }
        return LearnViewModel(repository, FeedingMissionRepository(dao)).apply {
            startMission(7, dao.scheduledAt, null, portionLevel = 2)
        }
    }

    private fun answerCorrectly(model: LearnViewModel) {
        model.selectQuizAnswer(model.currentQuizQuestion.correctAnswer)
    }

    private class MissionDao : FeedingOccurrenceDao {
        val scheduledAt = System.currentTimeMillis() + 60_000
        val rows = MutableStateFlow<List<FeedingOccurrenceEntity>>(emptyList())
        var saveGate: CompletableDeferred<Unit>? = null
        var failSave = false
        var ignoreSave = false
        var failCompletion = false
        var completions = 0
        override suspend fun get(occurrenceId: String) = rows.value.find { it.occurrenceId == occurrenceId }
        override fun observeAll() = rows
        override fun observeCompletedMissions() = rows.map { list -> list.filter { it.missionStatus == "COMPLETED" } }
        override fun observeTotalPoints() = rows.map { list -> list.sumOf { it.pointsAwarded } }
        override fun observeCompletedCount() = rows.map { list -> list.count { it.missionStatus == "COMPLETED" } }
        override suspend fun insertIfAbsent(occurrence: FeedingOccurrenceEntity): Long {
            if (get(occurrence.occurrenceId) != null) return -1
            upsert(occurrence)
            return 1
        }
        override suspend fun upsert(occurrence: FeedingOccurrenceEntity) {
            rows.value = rows.value.filterNot { it.occurrenceId == occurrence.occurrenceId } + occurrence
        }
        override suspend fun startIfPending(id: String, now: Long): Int {
            val row = get(id)?.takeIf { it.missionStatus == "PENDING" } ?: return 0
            upsert(row.copy(missionStatus = "IN_PROGRESS", updatedAtEpochMillis = now))
            return 1
        }
        override suspend fun replaceQuestions(id: String, expected: String?, snapshot: String, now: Long): Int {
            val row = get(id)?.takeIf { it.missionStatus != "COMPLETED" && it.questionsSnapshot == expected } ?: return 0
            upsert(row.copy(questionsSnapshot = snapshot, correctAnswers = 0, updatedAtEpochMillis = now))
            return 1
        }
        override suspend fun recordCorrectAnswer(occurrenceId: String, correctAnswers: Int, updatedAt: Long): Int {
            saveGate?.await()
            check(!failSave) { "Simulated storage failure" }
            if (ignoreSave) return 0
            val row = get(occurrenceId)?.takeIf { it.missionStatus != "COMPLETED" && it.correctAnswers < correctAnswers } ?: return 0
            upsert(row.copy(correctAnswers = correctAnswers, updatedAtEpochMillis = updatedAt))
            return 1
        }
        override suspend fun completeMission(occurrenceId: String, correctAnswers: Int, completedAt: Long, points: Int): Int {
            check(!failCompletion) { "Simulated completion failure" }
            val row = get(occurrenceId)?.takeIf { it.missionStatus != "COMPLETED" } ?: return 0
            completions++
            upsert(row.copy(missionStatus = "COMPLETED", correctAnswers = correctAnswers, completedAtEpochMillis = completedAt, pointsAwarded = points))
            return 1
        }
    }
}
