package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModelStore
import com.tecsup.petmin.data.MissionQuestions
import com.tecsup.petmin.data.ollama.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class LearnQuestionConsumptionTest {
    @Before fun setup() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun cleanup() { Dispatchers.resetMain() }

    @Test fun answeringWaitsForTheServerAndCannotStartADifferentQuizMeanwhile() = runTest {
        val source = Source().apply { gate = CompletableDeferred() }
        val vm = LearnViewModel(source)
        val store = ViewModelStore().apply { put("learn", vm) }
        try {
            vm.prepareQuiz()
            vm.selectQuizAnswer(0)
            assertTrue(vm.uiState.value.quizAnswerSaving)
            assertFalse(vm.uiState.value.quizAnswered)
            assertEquals(0, vm.uiState.value.quizScore)
            vm.selectQuizAnswer(1)
            vm.startRandomQuiz()
            assertEquals(1, source.generations)
            assertEquals(1, source.calls)
            source.gate!!.complete(Unit)
            assertTrue(vm.uiState.value.quizAnswered)
            assertEquals(1, vm.uiState.value.quizScore)
            advanceTimeBy(2_001)
            assertEquals(1, vm.uiState.value.quizQuestionIndex)
        } finally { store.clear() }
    }

    @Test fun lostAcknowledgementRetriesTheSameQuestionWithoutAwardingProgressTwice() = runTest {
        val source = Source().apply { failOnce = true }
        val vm = LearnViewModel(source)
        val store = ViewModelStore().apply { put("learn", vm) }
        try {
            vm.prepareQuiz()
            vm.selectQuizAnswer(0)
            assertNotNull(vm.uiState.value.quizAnswerError)
            assertFalse(vm.uiState.value.quizAnswered)
            assertEquals(0, vm.uiState.value.quizScore)
            vm.retryMissionSave()
            assertNull(vm.uiState.value.quizAnswerError)
            assertEquals(1, vm.uiState.value.quizScore)
            assertEquals(2, source.calls)
            assertEquals(1, source.used.size)
            vm.submitQuizAnswer()
            assertEquals(2, source.calls)
        } finally { store.clear() }
    }

    @Test fun aWrongAnswerIsRecordedButDoesNotAdvanceOrIncreaseScore() = runTest {
        val source = Source()
        val vm = LearnViewModel(source)
        val store = ViewModelStore().apply { put("learn", vm) }
        try {
            vm.prepareQuiz()
            vm.selectQuizAnswer(2)
            advanceTimeBy(3_000)
            assertEquals(false, vm.uiState.value.quizCorrect)
            assertEquals(0, vm.uiState.value.quizQuestionIndex)
            assertEquals(0, vm.uiState.value.quizScore)
            assertEquals(1, source.used.size)
        } finally { store.clear() }
    }

    @Test fun missionSnapshotKeepsAttemptIdentityAndOptionOrderAcrossRestarts() {
        val questions = Source().questions
        assertEquals(questions, MissionQuestions.decode(MissionQuestions.encode(questions)))
    }

    private class Source : OllamaChatRepository {
        val questions = List(5) { index -> OllamaQuizQuestion("Tema", "Pregunta de prueba $index", listOf("Correcta", "B", "C", "D"), 0,
            "Explicación de prueba", "a13665b3-b9f0-40a8-a2d8-761107cb79f7", index + 1L) }
        var gate: CompletableDeferred<Unit>? = null
        var failOnce = false
        var generations = 0
        var calls = 0
        val used = mutableSetOf<Long>()
        override suspend fun sendConversation(messages: List<OllamaChatMessage>) = ""
        override suspend fun generateCareQuiz(): List<OllamaQuizQuestion> { generations++; return questions }
        override suspend fun recordQuizAnswer(question: OllamaQuizQuestion, selectedAnswer: Int) {
            calls++
            gate?.await()
            used.add(checkNotNull(question.learnQuestionId))
            if (failOnce) { failOnce = false; throw OllamaChatException("Sin confirmación de prueba") }
        }
    }
}
