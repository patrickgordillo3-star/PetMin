package com.tecsup.petmin.ui.components

import com.tecsup.petmin.viewmodel.LearnUiState

enum class QuizSoundCue { CORRECT, INCORRECT, COMPLETE }

/** Celebrate the result, rather than a pending or failed mission save. */
fun quizSoundCue(state: LearnUiState): QuizSoundCue? {
    if (!state.quizAnswered || state.quizQuestions.isEmpty()) return null
    if (state.quizCorrect == false) return QuizSoundCue.INCORRECT
    if (state.quizCorrect != true) return null
    val finished = state.quizQuestionIndex == state.quizQuestions.lastIndex &&
        state.quizScore == state.quizQuestions.size
    if (!finished) return QuizSoundCue.CORRECT
    return if (state.mission == null || state.mission.missionStatus == "COMPLETED") QuizSoundCue.COMPLETE else null
}
