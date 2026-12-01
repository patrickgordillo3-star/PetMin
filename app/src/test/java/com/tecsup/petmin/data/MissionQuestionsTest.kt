package com.tecsup.petmin.data

import com.tecsup.petmin.data.ollama.OllamaQuizQuestion
import org.junit.Assert.*
import org.junit.Test

class MissionQuestionsTest {
    private val questions = List(5) { index ->
        OllamaQuizQuestion("Tema $index", "¿Pregunta $index con ñ y tildes?", listOf("Sí", "No", "Pedir ayuda"), index % 3, "Explicación $index 🐾")
    }

    @Test fun snapshotRestoresTheEntireOrderedQuestionSetIncludingCorrectAnswers() {
        assertEquals(questions, MissionQuestions.decode(MissionQuestions.encode(questions)))
    }

    @Test fun malformedOrTruncatedSnapshotsAreNotTreatedAsValidQuestions() {
        val encoded = MissionQuestions.encode(questions)
        listOf("", "garbage", encoded.dropLast(2), encoded + "00").forEach { value ->
            assertThrows(Exception::class.java) { MissionQuestions.decode(value) }
        }
    }

    @Test fun invalidQuestionSetsAreRejectedBeforeTheyCanBeSaved() {
        assertThrows(IllegalArgumentException::class.java) { MissionQuestions.encode(questions.take(4)) }
        assertThrows(IllegalArgumentException::class.java) { MissionQuestions.encode(questions.map { it.copy(correctAnswer = 99) }) }
    }

    @Test fun fourOptionPurchasedQuestionsRoundTripWithoutLosingTheCorrectAnswer() {
        val purchased = questions.map { it.copy(options = listOf("One", "Two", "Three", "Four"), correctAnswer = 3) }
        assertEquals(purchased, MissionQuestions.decode(MissionQuestions.encode(purchased)))
    }

    @Test fun legacyThreeOptionMissionsStillRestore() {
        val buffer = java.io.ByteArrayOutputStream()
        java.io.DataOutputStream(buffer).use { output ->
            output.writeInt(1)
            questions.forEach { question ->
                output.writeUTF(question.topic); output.writeUTF(question.prompt)
                question.options.forEach(output::writeUTF)
                output.writeInt(question.correctAnswer); output.writeUTF(question.explanation)
            }
        }
        val legacy = buffer.toByteArray().joinToString("") { "%02x".format(it) }
        assertEquals(questions, MissionQuestions.decode(legacy))
    }
}
