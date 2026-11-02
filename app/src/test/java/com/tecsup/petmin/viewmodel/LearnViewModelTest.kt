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

@OptIn(ExperimentalCoroutinesApi::class)
class LearnViewModelTest {
    @Before fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun sendsQuestionAndDisplaysRealRepositoryAnswer() = runTest {
        val viewModel = LearnViewModel(FakeChatRepository { "Ofrece agua limpia cada día." })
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
        val viewModel = LearnViewModel(FakeChatRepository {
            "## Hidratación\nOfrece **agua fresca y limpia** todos los días. Mantén su recipiente accesible. Si deja de beber, consulta a un veterinario."
        })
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
        val viewModel = LearnViewModel(FakeChatRepository { error("No debe llamar al repositorio") })
        viewModel.updateQuestion("  ")
        viewModel.sendQuestion()
        assertTrue(viewModel.uiState.value.messages.isEmpty())
    }

    @Test
    fun exposesConnectionErrorAndAllowsRetry() = runTest {
        var calls = 0
        val viewModel = LearnViewModel(FakeChatRepository {
            calls++
            if (calls == 1) throw OllamaChatException("No se pudo conectar con Ollama.")
            "Consulta a un adulto si tienes dudas."
        })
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

    private class FakeChatRepository(private val response: suspend () -> String) : OllamaChatRepository {
        override suspend fun sendConversation(messages: List<OllamaChatMessage>): String = response()
    }
}
