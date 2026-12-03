package com.tecsup.petmin.data.education

import kotlinx.coroutines.runBlocking
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TutorQuizRepositoryTest {
    @Test
    fun choosesFiveValidRandomQuestionsFromTheFiftyQuestionBankWithoutNetworkCalls() = runBlocking {
        val history = InMemoryQuizQuestionHistory()
        val api = UnusedApi()
        val repository = DefaultTutorRepository(api, questionHistory = history)

        val firstChallenge = repository.generateCareQuiz()
        val secondChallenge = repository.generateCareQuiz()

        assertEquals(50, CareQuizQuestionBank.questions.size)
        assertEquals(5, firstChallenge.size)
        assertEquals(5, secondChallenge.size)
        assertEquals(5, firstChallenge.map { it.prompt }.distinct().size)
        assertTrue((firstChallenge + secondChallenge).all { it.options.size == 3 && it.correctAnswer in 0..2 && it.explanation.isNotBlank() })
        assertTrue((firstChallenge.map { it.prompt }.toSet() intersect secondChallenge.map { it.prompt }.toSet()).isEmpty())
        assertEquals(0, api.calls)
    }

    @Test
    fun startsANewCycleOnlyAfterTheQuestionBankHasBeenUsed() {
        val history = InMemoryQuizQuestionHistory()
        val selected = (0 until 10).flatMap { CareQuizQuestionBank.chooseFive(history, kotlin.random.Random(it)) }

        assertEquals(50, selected.map { it.prompt }.distinct().size)
        val nextChallenge = CareQuizQuestionBank.chooseFive(history, kotlin.random.Random(11))
        assertEquals(5, nextChallenge.size)
        assertEquals(5, nextChallenge.map { it.prompt }.distinct().size)
    }

    @Test
    fun storesQuestionHistoryAcrossRepositoryInstances() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.getSharedPreferences("quiz_history_test", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        try {
            SharedPreferencesQuizQuestionHistory(preferences).save(listOf("Pregunta ya usada"))
            assertEquals(listOf("Pregunta ya usada"), SharedPreferencesQuizQuestionHistory(preferences).load())
        } finally {
            preferences.edit().clear().commit()
        }
    }

    private class UnusedApi : TutorChatApi {
        var calls = 0
        override suspend fun chat(messages: List<TutorMessage>): String { calls++; error("El cuestionario no debe llamar al asistente") }
        override suspend fun chatJson(messages: List<TutorMessage>): String { calls++; error("El cuestionario no debe llamar al asistente") }
    }
}
