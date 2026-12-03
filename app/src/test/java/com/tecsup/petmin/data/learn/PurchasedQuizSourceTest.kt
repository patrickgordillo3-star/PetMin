package com.tecsup.petmin.data.learn

import com.tecsup.petmin.data.education.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class PurchasedQuizSourceTest {
    private val api = object : TutorChatApi {
        override suspend fun chat(messages: List<TutorMessage>) = error("The quiz must not call the chat assistant")
    }
    @Test fun usesThePurchasedPackageInsteadOfTheLocalBank() = runTest {
        val purchased = List(5) { QuizQuestion("Topic", "Question $it", listOf("A", "B", "C", "D"), 3, "Explanation") }
        val repository = DefaultTutorRepository(api, purchasedQuiz = { purchased })
        assertEquals(purchased, repository.generateCareQuiz())
    }
    @Test fun accessDeniedDoesNotFallBackToUnpurchasedQuestions() = runTest {
        val repository = DefaultTutorRepository(api, purchasedQuiz = { throw TutorException("No purchased packages") })
        try { repository.generateCareQuiz(); fail("Should not generate local questions") }
        catch (e: TutorException) { assertEquals("No purchased packages", e.userMessage) }
    }
}
