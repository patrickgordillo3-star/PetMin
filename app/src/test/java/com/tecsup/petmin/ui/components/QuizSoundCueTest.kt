package com.tecsup.petmin.ui.components

import com.tecsup.petmin.data.FeedingOccurrenceEntity
import com.tecsup.petmin.viewmodel.LearnUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuizSoundCueTest {
    private val finished = LearnUiState(quizAnswered = true, quizCorrect = true, quizQuestionIndex = 4, quizScore = 5)

    @Test fun regularAnswerUsesTheCorrectSound() {
        assertEquals(QuizSoundCue.CORRECT, quizSoundCue(finished.copy(quizQuestionIndex = 0, quizScore = 1)))
    }

    @Test fun lastIncorrectAnswerDoesNotCelebrate() {
        assertEquals(QuizSoundCue.INCORRECT, quizSoundCue(finished.copy(quizCorrect = false, quizScore = 4)))
    }

    @Test fun freeQuizFinishesWithTheSpecialCelebration() {
        assertEquals(QuizSoundCue.COMPLETE, quizSoundCue(finished))
    }

    @Test fun missionCelebratesOnlyAfterCompletionIsSaved() {
        val mission = FeedingOccurrenceEntity("test", 1, 1000, null, missionStatus = "IN_PROGRESS")
        assertNull(quizSoundCue(finished.copy(mission = mission, missionSaving = true)))
        assertNull(quizSoundCue(finished.copy(mission = mission, missionSaveError = "Error de guardado")))
        assertEquals(QuizSoundCue.COMPLETE, quizSoundCue(finished.copy(mission = mission.copy(missionStatus = "COMPLETED"))))
    }

    @Test fun unansweredAndEmptyQuizzesDoNotCelebrate() {
        assertNull(quizSoundCue(LearnUiState()))
        assertNull(quizSoundCue(finished.copy(quizAnswered = false)))
        assertNull(quizSoundCue(finished.copy(quizQuestions = emptyList())))
    }
}
