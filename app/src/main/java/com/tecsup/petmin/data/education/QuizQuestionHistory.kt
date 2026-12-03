package com.tecsup.petmin.data.education

import android.content.SharedPreferences
import org.json.JSONArray

interface QuizQuestionHistory {
    fun load(): List<String>
    fun save(questions: List<String>)
}

class InMemoryQuizQuestionHistory(initialQuestions: List<String> = emptyList()) : QuizQuestionHistory {
    private val questions = initialQuestions.toMutableList()

    override fun load(): List<String> = questions.toList()

    override fun save(questions: List<String>) {
        this.questions += questions
        while (this.questions.size > MAX_SAVED_QUESTIONS) this.questions.removeAt(0)
    }
}

class SharedPreferencesQuizQuestionHistory(
    private val preferences: SharedPreferences
) : QuizQuestionHistory {
    override fun load(): List<String> = runCatching {
        val json = JSONArray(preferences.getString(KEY_QUESTIONS, "[]"))
        (0 until json.length()).mapNotNull { json.optString(it).takeIf(String::isNotBlank) }
    }.getOrDefault(emptyList())

    override fun save(questions: List<String>) {
        val combined = (load() + questions).takeLast(MAX_SAVED_QUESTIONS)
        val json = JSONArray().apply { combined.forEach(::put) }
        preferences.edit().putString(KEY_QUESTIONS, json.toString()).apply()
    }

    private companion object {
        // Historical storage key: retain saved quiz history without any service connection.
        const val KEY_QUESTIONS = "ollama_quiz_question_history"
    }
}

private const val MAX_SAVED_QUESTIONS = 500
