package com.tecsup.petmin.data.education

data class QuizQuestion(
    val topic: String,
    val prompt: String,
    val options: List<String>,
    val correctAnswer: Int,
    val explanation: String,
    val learnAttemptId: String? = null,
    val learnQuestionId: Long? = null,
    val answeredCorrectly: Boolean = false
)
