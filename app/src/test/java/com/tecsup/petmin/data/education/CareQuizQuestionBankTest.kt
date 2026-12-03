package com.tecsup.petmin.data.education

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CareQuizQuestionBankTest {
    @Test
    fun bankHasFiftyCompleteQuestionsWithValidAnswers() {
        assertEquals(50, CareQuizQuestionBank.questions.size)
        CareQuizQuestionBank.questions.forEach { question ->
            assertTrue(question.topic.isNotBlank())
            assertTrue(question.prompt.isNotBlank())
            assertEquals(3, question.options.size)
            assertEquals(3, question.options.distinct().size)
            assertTrue(question.correctAnswer in question.options.indices)
            assertTrue(question.explanation.isNotBlank())
        }
        assertEquals(setOf(0, 1, 2), CareQuizQuestionBank.questions.map { it.correctAnswer }.toSet())
    }

    @Test
    fun randomlySelectsFiveAndAvoidsRepeatingUntilTheBankHasBeenUsed() {
        val history = InMemoryQuizQuestionHistory()
        val challenges = (0 until 10).map { CareQuizQuestionBank.chooseFive(history, Random(it)) }

        assertTrue(challenges.all { it.size == 5 && it.map { question -> question.prompt }.distinct().size == 5 })
        assertEquals(50, challenges.flatten().map { it.prompt }.distinct().size)

        val next = CareQuizQuestionBank.chooseFive(history, Random(11))
        assertEquals(5, next.size)
        assertEquals(5, next.map { it.prompt }.distinct().size)
    }
}
