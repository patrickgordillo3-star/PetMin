package com.tecsup.petmin.viewmodel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.tecsup.petmin.data.ollama.OllamaChatException
import com.tecsup.petmin.data.ollama.OllamaChatMessage
import com.tecsup.petmin.data.ollama.OllamaChatRepository
import com.tecsup.petmin.data.ollama.OllamaQuizQuestion

@OptIn(ExperimentalCoroutinesApi::class)
class LearnViewModelTest {
    @Before fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun quizHasFiveTopicsAndCorrectAnswersAreAccepted() = runTest {
        val viewModel = LearnViewModel(FakeChatRepository(response = { "" }))
        assertEquals(5, careQuizQuestions.size)
        assertEquals(listOf("Agua limpia", "Alimentación responsable", "Bienestar", "Higiene", "Cuidado y seguridad"), careQuizQuestions.map { it.topic })
        assertEquals(listOf(1, 1, 1, 1, 2), careQuizQuestions.map { it.correctAnswer })
        assertEquals("¿Qué debes hacer si el recipiente de agua de tu mascota está sucio?", careQuizQuestions.first().prompt)
        assertEquals("Si tu mascota parece enferma o actúa de manera extraña, ¿qué debes hacer?", careQuizQuestions.last().prompt)
        careQuizQuestions.forEachIndexed { index, question ->
            assertEquals(3, question.options.size)
            if (index > 0) viewModel.nextQuizQuestion()
            viewModel.selectQuizAnswer(question.correctAnswer)
            viewModel.submitQuizAnswer()
            assertEquals(true, viewModel.uiState.value.quizCorrect)
            assertEquals(DogExpression.HAPPY, viewModel.dogExpression)
        }
        assertEquals(5, viewModel.uiState.value.quizScore)
    }

    @Test
    fun incorrectQuizAnswerShowsSadDogAndRetryClearsSelection() = runTest {
        val viewModel = LearnViewModel(FakeChatRepository(response = { "" }))
        viewModel.selectQuizAnswer(0)
        viewModel.submitQuizAnswer()

        assertEquals(false, viewModel.uiState.value.quizCorrect)
        assertEquals(DogExpression.SAD, viewModel.dogExpression)
        viewModel.retryQuizAnswer()

        assertEquals(null, viewModel.uiState.value.quizSelectedAnswer)
        assertEquals(false, viewModel.uiState.value.quizAnswered)
        assertEquals(null, viewModel.uiState.value.quizCorrect)
        assertEquals(DogExpression.NEUTRAL, viewModel.dogExpression)
        assertEquals(0, viewModel.uiState.value.quizScore)
    }

    @Test
    fun freeChallengeUsesRepositoryQuestionsAndScoresAnswersInTheApp() = runTest {
        val generated = (0 until 5).map { index ->
            OllamaQuizQuestion(
                topic = "Tema $index",
                prompt = "Pregunta generada $index",
                options = listOf("Opción correcta", "Otra opción", "Una tercera opción"),
                correctAnswer = 0,
                explanation = "Explicación educativa $index"
            )
        }
        val viewModel = LearnViewModel(FakeChatRepository(response = { "" }, quiz = { generated }))

        viewModel.startRandomQuiz()

        assertFalse(viewModel.uiState.value.isGeneratingQuiz)
        assertEquals(generated.map { it.prompt }, viewModel.uiState.value.quizQuestions.map { it.prompt })
        assertEquals("Pregunta generada 0", viewModel.currentQuizQuestion.prompt)
        viewModel.selectQuizAnswer(0)
        viewModel.submitQuizAnswer()
        assertEquals(1, viewModel.uiState.value.quizScore)
        assertEquals(null, viewModel.uiState.value.mission)
        viewModel.nextQuizQuestion()
        assertEquals("Pregunta generada 1", viewModel.currentQuizQuestion.prompt)
    }

    @Test
    fun preparesRandomQuestionsOnceBeforeOpeningTheNextChallenge() = runTest {
        var generationCalls = 0
        val generated = (0 until 5).map { index ->
            OllamaQuizQuestion("Tema $index", "Pregunta $index", listOf("A", "B", "C"), 0, "Explicación $index")
        }
        val viewModel = LearnViewModel(FakeChatRepository(response = { "" }, quiz = { generationCalls++; generated }))

        viewModel.prepareQuiz()
        viewModel.prepareQuiz()

        assertEquals(1, generationCalls)
        assertTrue(viewModel.uiState.value.quizPrepared)
        assertEquals(5, viewModel.uiState.value.quizQuestions.size)
    }

    @Test
    fun freeChallengeShowsRepositoryErrorWithoutUsingFallbackQuestions() = runTest {
        val viewModel = LearnViewModel(FakeChatRepository(
            response = { "" },
            quiz = { throw OllamaChatException("No se pudo preparar el reto.") }
        ))

        viewModel.startRandomQuiz()

        assertFalse(viewModel.uiState.value.isGeneratingQuiz)
        assertNotNull(viewModel.uiState.value.quizGenerationError)
        assertTrue(viewModel.uiState.value.quizQuestions.isEmpty())
    }

    @Test
    fun sendsQuestionAndDisplaysRealRepositoryAnswer() = runTest {
        val viewModel = LearnViewModel(FakeChatRepository(response = { "Ofrece agua limpia cada día." }))
        viewModel.updateQuestion("  ¿Cómo cuido su hidratación?  ")

        viewModel.sendQuestion()

        assertEquals("", viewModel.uiState.value.question)
        assertEquals(
            listOf(
                OllamaChatMessage("user", "¿Cómo cuido su hidratación?"),
                OllamaChatMessage("assistant", "Ofrece agua limpia cada día.")
            ),
            viewModel.uiState.value.messages
        )
        assertFalse(viewModel.uiState.value.isResponding)
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }

    @Test
    fun removesSimpleMarkdownFromDisplayedTutorAnswerAndKeepsItConcise() = runTest {
        val viewModel = LearnViewModel(FakeChatRepository(response = {
            "## Hidratación\nOfrece **agua fresca y limpia** todos los días. Mantén su recipiente accesible. Si deja de beber, consulta a un veterinario."
        }))
        viewModel.updateQuestion("Tengo un perrito")

        viewModel.sendQuestion()

        val answer = viewModel.uiState.value.messages.last().content
        assertFalse(answer.contains("**"))
        assertFalse(answer.contains("##"))
        assertEquals("Hidratación\nOfrece agua fresca y limpia todos los días. Mantén su recipiente accesible. Si deja de beber, consulta a un veterinario.", answer)
        assertTrue(answer.split(Regex("[.!?]+\\s*")).count { it.isNotBlank() } <= 3)
    }

    @Test
    fun blankQuestionIsIgnored() = runTest {
        val viewModel = LearnViewModel(FakeChatRepository(response = { error("No debe llamar al repositorio") }))
        viewModel.updateQuestion("  ")
        viewModel.sendQuestion()
        assertTrue(viewModel.uiState.value.messages.isEmpty())
    }

    @Test
    fun exposesConnectionErrorAndAllowsRetry() = runTest {
        var calls = 0
        val viewModel = LearnViewModel(FakeChatRepository(response = {
            calls++
            if (calls == 1) throw OllamaChatException("No se pudo conectar con Ollama.")
            "Consulta a un adulto si tienes dudas."
        }))
        viewModel.updateQuestion("¿Qué hago si mi mascota parece enferma?")

        viewModel.sendQuestion()

        assertNotNull(viewModel.uiState.value.errorMessage)
        assertEquals(1, viewModel.uiState.value.messages.size)
        assertEquals("user", viewModel.uiState.value.messages.single().role)
        viewModel.retryLastQuestion()

        assertEquals(2, calls)
        assertEquals("Consulta a un adulto si tienes dudas.", viewModel.uiState.value.messages.last().content)
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }

    private class FakeChatRepository(
        private val response: suspend () -> String,
        private val quiz: suspend () -> List<OllamaQuizQuestion> = { emptyList() }
    ) : OllamaChatRepository {
        override suspend fun sendConversation(messages: List<OllamaChatMessage>): String = response()
        override suspend fun generateCareQuiz(): List<OllamaQuizQuestion> = quiz()
    }
}
