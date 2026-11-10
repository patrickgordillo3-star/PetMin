package com.tecsup.petmin.data.ollama

data class OllamaQuizQuestion(
    val topic: String,
    val prompt: String,
    val options: List<String>,
    val correctAnswer: Int,
    val explanation: String
)
