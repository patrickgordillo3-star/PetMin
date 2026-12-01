package com.tecsup.petmin.data.learn

import com.tecsup.petmin.data.ollama.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class PurchasedQuizSourceTest {
    private val api = object : OllamaChatApi {
        override suspend fun chat(messages: List<OllamaChatMessage>) = error("The quiz must not call Ollama")
    }
    @Test fun usesThePurchasedPackageInsteadOfTheLocalBank() = runTest {
        val purchased = List(5) { OllamaQuizQuestion("Topic", "Question $it", listOf("A", "B", "C", "D"), 3, "Explanation") }
        val repository = DefaultOllamaChatRepository(api, purchasedQuiz = { purchased })
        assertEquals(purchased, repository.generateCareQuiz())
    }
    @Test fun accessDeniedDoesNotFallBackToUnpurchasedQuestions() = runTest {
        val repository = DefaultOllamaChatRepository(api, purchasedQuiz = { throw OllamaChatException("No purchased packages") })
        try { repository.generateCareQuiz(); fail("Should not generate local questions") }
        catch (e: OllamaChatException) { assertEquals("No purchased packages", e.userMessage) }
    }
}
