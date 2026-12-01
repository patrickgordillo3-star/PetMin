package com.tecsup.petmin.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tecsup.petmin.R
import com.tecsup.petmin.viewmodel.LearnUiState
import java.util.concurrent.ConcurrentHashMap

/** Observe new answers only: recomposition, rotation and restored results are silent. */
@Composable
fun GameAnswerSounds(state: LearnUiState) {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val sounds = remember(context, lifecycle) { GameSoundPlayer(context) }
    var lastAnswer by rememberSaveable { mutableLongStateOf(state.quizAnswerSequence) }

    DisposableEffect(sounds, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) sounds.stop()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            sounds.close()
        }
    }
    LaunchedEffect(state.quizAnswerSequence, state.mission?.missionStatus) {
        // A restored Activity may have saved its counter while its ViewModel was recreated.
        if (state.quizAnswerSequence < lastAnswer) lastAnswer = state.quizAnswerSequence
        if (state.quizAnswerSequence > lastAnswer) {
            val cue = quizSoundCue(state) ?: return@LaunchedEffect
            lastAnswer = state.quizAnswerSequence
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                sounds.play(cue)
            }
        }
    }
}

private class GameSoundPlayer(context: Context) : AutoCloseable {
    private val loaded = ConcurrentHashMap.newKeySet<Int>()
    private val pool = runCatching {
        SoundPool.Builder()
            .setMaxStreams(1)
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build())
            .build()
    }.getOrNull()
    private val correct: Int
    private val incorrect: Int
    private val complete: Int
    private var stream = 0

    init {
        pool?.setOnLoadCompleteListener { _, sample, status ->
            if (status == 0) loaded.add(sample)
        }
        correct = runCatching { pool?.load(context, R.raw.quiz_correct, 1) ?: 0 }.getOrDefault(0)
        incorrect = runCatching { pool?.load(context, R.raw.quiz_incorrect, 1) ?: 0 }.getOrDefault(0)
        complete = runCatching { pool?.load(context, R.raw.quiz_complete, 1) ?: 0 }.getOrDefault(0)
    }

    fun play(cue: QuizSoundCue) {
        val sample = when (cue) {
            QuizSoundCue.CORRECT -> correct
            QuizSoundCue.INCORRECT -> incorrect
            QuizSoundCue.COMPLETE -> complete
        }
        // Do not queue late feedback if decoding has not finished or audio is unavailable.
        if (sample !in loaded) return
        stop()
        stream = runCatching { pool?.play(sample, 0.55f, 0.55f, 1, 0, 1f) ?: 0 }.getOrDefault(0)
    }

    fun stop() {
        if (stream != 0) runCatching { pool?.stop(stream) }
        stream = 0
    }

    override fun close() {
        stop()
        runCatching { pool?.release() }
        loaded.clear()
    }
}
