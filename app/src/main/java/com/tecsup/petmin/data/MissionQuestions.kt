package com.tecsup.petmin.data

import com.tecsup.petmin.data.ollama.OllamaQuizQuestion
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream

/** Versioned local snapshot, compatible with Android 24 and JVM tests without platform JSON stubs. */
object MissionQuestions {
    fun encode(questions: List<OllamaQuizQuestion>): String {
        validate(questions)
        val buffer = ByteArrayOutputStream()
        DataOutputStream(buffer).use { output ->
            output.writeInt(3)
            questions.forEach { question ->
                output.writeUTF(question.topic)
                output.writeUTF(question.prompt)
                output.writeInt(question.options.size)
                question.options.forEach(output::writeUTF)
                output.writeInt(question.correctAnswer)
                output.writeUTF(question.explanation)
                output.writeBoolean(question.learnAttemptId != null)
                question.learnAttemptId?.let { output.writeUTF(it); output.writeLong(checkNotNull(question.learnQuestionId)) }
                output.writeBoolean(question.answeredCorrectly)
            }
        }
        val bytes = buffer.toByteArray()
        require(bytes.size <= 64_000) { "Las preguntas exceden el tamaño permitido." }
        val hex = "0123456789abcdef"
        return buildString(bytes.size * 2) {
            bytes.forEach { byte -> val value = byte.toInt() and 255; append(hex[value ushr 4]); append(hex[value and 15]) }
        }
    }

    fun decode(snapshot: String): List<OllamaQuizQuestion> {
        require(snapshot.length in 8..128_000 && snapshot.length % 2 == 0)
        val bytes = ByteArray(snapshot.length / 2) { index ->
            val high = snapshot[index * 2].digitToIntOrNull(16) ?: error("Preguntas guardadas inválidas.")
            val low = snapshot[index * 2 + 1].digitToIntOrNull(16) ?: error("Preguntas guardadas inválidas.")
            ((high shl 4) or low).toByte()
        }
        return DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            val version = input.readInt()
            require(version in 1..3)
            val questions = List(5) {
                val topic = input.readUTF()
                val prompt = input.readUTF()
                val count = if (version == 1) 3 else input.readInt()
                require(count in 3..4)
                val options = List(count) { input.readUTF() }
                val correct = input.readInt()
                val explanation = input.readUTF()
                val attempt = if (version >= 3 && input.readBoolean()) input.readUTF() else null
                val questionId = if (attempt != null) input.readLong() else null
                val answered = version >= 3 && input.readBoolean()
                OllamaQuizQuestion(topic, prompt, options, correct, explanation, attempt, questionId, answered)
            }
            require(input.available() == 0)
            validate(questions)
            questions
        }
    }

    private fun validate(questions: List<OllamaQuizQuestion>) {
        require(questions.size == 5)
        questions.forEach { question ->
            require(question.topic.isNotBlank() && question.prompt.isNotBlank() && question.explanation.isNotBlank())
            require(question.options.size in 3..4 && question.options.all { it.isNotBlank() } && question.options.distinct().size == question.options.size)
            require(question.correctAnswer in question.options.indices)
            require((listOf(question.topic, question.prompt, question.explanation) + question.options).all { it.length <= 4_000 })
        }
    }
}
