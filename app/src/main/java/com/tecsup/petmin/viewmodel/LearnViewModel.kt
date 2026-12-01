package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.petmin.data.ollama.OllamaChatException
import com.tecsup.petmin.data.ollama.OllamaChatMessage
import com.tecsup.petmin.data.ollama.OllamaChatRepository
import com.tecsup.petmin.data.ollama.OllamaQuizQuestion
import com.tecsup.petmin.data.FeedingMissionRepository
import com.tecsup.petmin.data.FeedingOccurrenceEntity
import com.tecsup.petmin.data.MissionQuestions
import com.tecsup.petmin.data.MealServoRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LearnUiState(
    val question: String = "",
    val messages: List<OllamaChatMessage> = emptyList(),
    val isResponding: Boolean = false,
    val errorMessage: String? = null,
    val quizQuestions: List<CareQuizQuestion> = careQuizQuestions,
    val quizPrepared: Boolean = false,
    val isGeneratingQuiz: Boolean = false,
    val quizGenerationError: String? = null,
    val quizQuestionIndex: Int = 0,
    val quizSelectedAnswer: Int? = null,
    val quizAnswered: Boolean = false,
    val quizCorrect: Boolean? = null,
    val quizAnswerSequence: Long = 0,
    val quizAnswerSaving: Boolean = false,
    val quizAnswerError: String? = null,
    val quizScore: Int = 0,
    val mission: FeedingOccurrenceEntity? = null,
    val completedMissions: Int = 0,
    val totalPoints: Int = 0,
    val missionSaving: Boolean = false,
    val servoInProgress: Boolean = false,
    val servoNotice: String? = null,
    val canCheckMealOpening: Boolean = false,
    val freeQuizPortionLevel: Int? = null,
    val canCheckFreeOpening: Boolean = false,
    val missionSaveError: String? = null,
    val quizNotice: String? = null,
    val progressLoading: Boolean = false,
    val progressErrorMessage: String? = null
)

data class CareQuizQuestion(
    val topic: String,
    val prompt: String,
    val options: List<String>,
    val correctAnswer: Int,
    val explanation: String,
    val source: OllamaQuizQuestion? = null
)

val careQuizQuestions = listOf(
    CareQuizQuestion("Agua limpia", "¿Qué debes hacer si el recipiente de agua de tu mascota está sucio?", listOf("Dejarlo así", "Limpiarlo y poner agua fresca", "Esconderlo"), 1, "Un recipiente limpio con agua fresca ayuda a mantener a tu mascota hidratada."),
    CareQuizQuestion("Alimentación responsable", "Antes de darle alimento a tu mascota, ¿qué debes comprobar?", listOf("Que ya haya comido bastante", "Que corresponda a su horario y porción indicada", "Que tenga hambre todo el día"), 1, "Respetar el horario y la porción indicada ayuda a cuidar su alimentación."),
    CareQuizQuestion("Bienestar", "¿Cómo puedes ayudar a que tu perro se mantenga activo y saludable?", listOf("Evitando que se mueva", "Jugando con él y dándole actividad adecuada", "Dejándolo solo siempre"), 1, "El juego seguro y la actividad adecuada ayudan a su bienestar."),
    CareQuizQuestion("Higiene", "¿Qué debes hacer si el plato de comida está sucio?", listOf("Seguir utilizándolo sin limpiarlo", "Avisar a un adulto y limpiarlo adecuadamente", "Añadir más comida encima"), 1, "Pide ayuda a una persona adulta para dejar limpio el plato antes de volver a usarlo."),
    CareQuizQuestion("Cuidado y seguridad", "Si tu mascota parece enferma o actúa de manera extraña, ¿qué debes hacer?", listOf("Darle cualquier medicamento", "Ignorarla", "Avisar a un adulto para buscar orientación veterinaria"), 2, "Una persona adulta puede ayudarte a buscar orientación veterinaria segura.")
)

enum class DogExpression { NEUTRAL, HAPPY, SAD }

class LearnViewModel(
    private val repository: OllamaChatRepository,
    private val missionRepository: FeedingMissionRepository? = null,
    private val mealServoRepository: MealServoRepository? = null,
    initialQuestions: List<CareQuizQuestion> = careQuizQuestions
) : ViewModel() {
    private val _uiState = MutableStateFlow(LearnUiState(quizQuestions = initialQuestions, progressLoading = missionRepository != null))
    private var quizJob: Job? = null
    private var quizAdvanceJob: Job? = null
    private var freeQuizId = java.util.UUID.randomUUID().toString()
    val uiState: StateFlow<LearnUiState> = _uiState.asStateFlow()
    val currentQuizQuestion: CareQuizQuestion
        get() {
            val questions = _uiState.value.quizQuestions.ifEmpty { careQuizQuestions }
            return questions[_uiState.value.quizQuestionIndex.coerceIn(questions.indices)]
        }
    val dogExpression: DogExpression
        get() = when (_uiState.value.quizCorrect) {
            true -> DogExpression.HAPPY
            false -> DogExpression.SAD
            null -> DogExpression.NEUTRAL
        }

    init {
        missionRepository?.let { missions ->
            viewModelScope.launch {
                flow { emitAll(combine(missions.observeCompletedCount(), missions.observeTotalPoints()) { count, points -> count to points }) }
                    .catch { _uiState.value = _uiState.value.copy(progressLoading = false, progressErrorMessage = "No se pudo cargar el progreso guardado.") }
                    .collect { (count, points) -> _uiState.value = _uiState.value.copy(completedMissions = count, totalPoints = points,
                        progressLoading = false, progressErrorMessage = null) }
            }
        }
    }

    fun startMission(scheduleId: Long, scheduledAtEpochMillis: Long, amountGrams: Int?, portionLevel: Int? = null, notificationLeadMinutes: Int = 30) {
        val missions = missionRepository ?: return
        if (_uiState.value.servoInProgress || _uiState.value.missionSaving || _uiState.value.quizAnswerSaving) return
        if (notificationLeadMinutes !in 0..1440 || scheduledAtEpochMillis - notificationLeadMinutes * 60_000L > System.currentTimeMillis()) return
        quizAdvanceJob?.cancel()
        quizJob?.cancel()
        val occurrenceId = FeedingOccurrenceEntity.idFor(scheduleId, scheduledAtEpochMillis)
        _uiState.value = _uiState.value.copy(missionSaving = true, isGeneratingQuiz = true, quizGenerationError = null, quizAnswerError = null, servoNotice = null, canCheckMealOpening = false, canCheckFreeOpening = false)
        quizJob = viewModelScope.launch {
            var missionCreated = false
            var createdMission: FeedingOccurrenceEntity? = null
            try {
                val opened = missions.startMission(FeedingOccurrenceEntity(
                    occurrenceId = occurrenceId,
                    scheduleId = scheduleId,
                    scheduledAtEpochMillis = scheduledAtEpochMillis,
                    amountGrams = amountGrams,
                    portionLevel = portionLevel
                ))
                missionCreated = true
                createdMission = opened
                val (mission, questions) = prepareMissionQuestions(opened)
                createdMission = mission
                _uiState.value = _uiState.value.copy(
                    mission = mission,
                    canCheckMealOpening = mission.missionStatus == "COMPLETED" && mission.feedingStatus == "PLANNED",
                    quizNotice = if (opened.correctAnswers > 0 && opened.missionStatus != "COMPLETED" && opened.questionsSnapshot != mission.questionsSnapshot)
                        "Se recuperaron las preguntas del reto. El progreso anterior sin preguntas guardadas se reinició." else null,
                    quizQuestions = questions.map { CareQuizQuestion(it.topic, it.prompt, it.options, it.correctAnswer, it.explanation, it) },
                    quizPrepared = true,
                    isGeneratingQuiz = false,
                    quizGenerationError = null,
                    quizQuestionIndex = if (mission.missionStatus == "COMPLETED") careQuizQuestions.lastIndex else mission.correctAnswers.coerceIn(0, careQuizQuestions.lastIndex),
                    quizSelectedAnswer = null,
                    quizAnswered = mission.missionStatus == "COMPLETED",
                    quizCorrect = if (mission.missionStatus == "COMPLETED") true else null,
                    quizScore = mission.correctAnswers,
                    missionSaveError = null
                )
            } catch (e: CancellationException) { throw e }
            catch (e: OllamaChatException) {
                _uiState.value = _uiState.value.copy(
                    mission = createdMission ?: _uiState.value.mission,
                    isGeneratingQuiz = false,
                    quizGenerationError = e.userMessage,
                    missionSaveError = null
                )
            }
            catch (_: Exception) {
                if (missionCreated) {
                    _uiState.value = _uiState.value.copy(
                        mission = createdMission,
                        isGeneratingQuiz = false,
                        quizGenerationError = "No se pudo preparar este reto. Inténtalo otra vez.",
                        missionSaveError = null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isGeneratingQuiz = false,
                        missionSaveError = "No se pudo guardar el progreso de esta misión."
                    )
                }
            } finally { _uiState.value = _uiState.value.copy(missionSaving = false) }
        }
    }

    fun selectQuizAnswer(answer: Int) {
        val state = _uiState.value
        if (state.quizQuestions.isNotEmpty() && !state.isGeneratingQuiz && !state.quizAnswered && !state.quizAnswerSaving && !state.missionSaving && !state.servoInProgress && answer in currentQuizQuestion.options.indices) {
            _uiState.value = state.copy(quizSelectedAnswer = answer)
            submitQuizAnswer()
        }
    }

    fun submitQuizAnswer() {
        val state = _uiState.value
        val answer = state.quizSelectedAnswer ?: return
        if (state.quizQuestions.isEmpty() || state.isGeneratingQuiz || state.quizAnswered || state.quizAnswerSaving || state.missionSaving || state.servoInProgress) return
        val source = currentQuizQuestion.source
        if (source?.learnAttemptId != null) {
            _uiState.value = state.copy(quizAnswerSaving = true, quizAnswerError = null)
            viewModelScope.launch {
                try {
                    repository.recordQuizAnswer(source, answer)
                    _uiState.value = _uiState.value.copy(quizAnswerSaving = false)
                    applyQuizAnswer(_uiState.value, answer)
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) {
                    _uiState.value = _uiState.value.copy(quizAnswerSaving = false,
                        quizAnswerError = (e as? OllamaChatException)?.userMessage ?: "No se pudo guardar la respuesta. Reintenta antes de continuar.")
                }
            }
        } else applyQuizAnswer(state, answer)
    }

    private fun applyQuizAnswer(state: LearnUiState, answer: Int) {
        val correct = answer == currentQuizQuestion.correctAnswer
        _uiState.value = state.copy(
            quizAnswered = true,
            quizCorrect = correct,
            quizAnswerSequence = state.quizAnswerSequence + 1,
            quizScore = state.quizScore + if (correct) 1 else 0
        )
        if (correct && state.mission != null) {
            persistMissionAnswer(state.mission.occurrenceId, state.quizScore + 1, state.quizQuestionIndex == state.quizQuestions.lastIndex)
        } else if (correct) {
            if (state.quizQuestionIndex == state.quizQuestions.lastIndex && state.quizScore + 1 == state.quizQuestions.size) {
                _uiState.value = _uiState.value.copy(canCheckFreeOpening = true)
                checkFreeQuizOpening()
            } else scheduleNextQuizQuestion()
        }
    }

    fun selectFreeQuizPortion(level: Int) {
        val state = _uiState.value
        if (state.mission != null || state.servoInProgress || state.isGeneratingQuiz ||
            (state.quizAnswered && state.quizQuestionIndex == state.quizQuestions.lastIndex && !state.canCheckFreeOpening) ||
            !com.tecsup.petmin.data.VisualPortion.isValid(level)) return
        _uiState.value = state.copy(freeQuizPortionLevel = level)
    }

    fun checkFreeQuizOpening() {
        val state = _uiState.value
        val service = mealServoRepository ?: return
        if (state.mission != null || !state.canCheckFreeOpening || state.servoInProgress || state.isGeneratingQuiz ||
            state.quizQuestions.isEmpty() || state.quizScore != state.quizQuestions.size ||
            state.quizQuestionIndex != state.quizQuestions.lastIndex || !state.quizAnswered || state.quizCorrect != true) return
        _uiState.value = state.copy(servoInProgress = true, canCheckFreeOpening = false,
            servoNotice = "Esperando al ESP32 para abrir la porción del reto libre…")
        val id = freeQuizId
        viewModelScope.launch {
            try {
                val result = service.openForCompletedFreeQuiz(id, state.freeQuizPortionLevel)
                _uiState.value = _uiState.value.copy(servoNotice = result.message, canCheckFreeOpening = result.canRetry)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                _uiState.value = _uiState.value.copy(servoNotice = "No se pudo confirmar la apertura del reto libre. No se repetirá la orden.")
            } finally { _uiState.value = _uiState.value.copy(servoInProgress = false) }
        }
    }

    private fun persistMissionAnswer(occurrenceId: String, correctAnswers: Int, completes: Boolean) {
        val missions = missionRepository ?: return
        if (_uiState.value.missionSaving) return
        _uiState.value = _uiState.value.copy(missionSaving = true)
        viewModelScope.launch {
            var savedSuccessfully = false
            try {
                missions.recordCorrectAnswer(occurrenceId, correctAnswers)
                if (completes) missions.completeMission(occurrenceId, correctAnswers)
                val savedMission = missions.getOccurrence(occurrenceId)
                check(savedMission != null && savedMission.correctAnswers >= correctAnswers &&
                    (!completes || savedMission.missionStatus == "COMPLETED"))
                val current = _uiState.value
                if (current.mission?.occurrenceId == occurrenceId) {
                    _uiState.value = current.copy(mission = savedMission ?: current.mission, missionSaveError = null)
                }
                if (completes && savedMission?.missionStatus == "COMPLETED") openCompletedMeal(occurrenceId)
                savedSuccessfully = true
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                _uiState.value = _uiState.value.copy(missionSaveError = "La respuesta fue correcta, pero no se pudo guardar la misión.")
            } finally { _uiState.value = _uiState.value.copy(missionSaving = false) }
            if (savedSuccessfully && !completes) scheduleNextQuizQuestion()
        }
    }

    private fun scheduleNextQuizQuestion() {
        quizAdvanceJob?.cancel()
        val answered = _uiState.value
        if (answered.quizQuestionIndex >= answered.quizQuestions.lastIndex) return
        quizAdvanceJob = viewModelScope.launch {
            // Keep the explanation visible before moving on; only saved answers may advance.
            delay(2_000)
            val current = _uiState.value
            if (current.quizQuestions === answered.quizQuestions &&
                current.quizQuestionIndex == answered.quizQuestionIndex &&
                current.mission?.occurrenceId == answered.mission?.occurrenceId) {
                nextQuizQuestion()
            }
        }
    }

    private suspend fun openCompletedMeal(id: String) {
        val service = mealServoRepository ?: return
        _uiState.value = _uiState.value.copy(servoInProgress = true, canCheckMealOpening = false, servoNotice = "Esperando la conexión y confirmación del ESP32 para abrir esta comida…")
        try {
            val notice = service.openForCompletedMission(id)
            _uiState.value = _uiState.value.copy(servoNotice = notice)
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) {
            _uiState.value = _uiState.value.copy(servoNotice = "No se pudo confirmar la apertura por reto. El respaldo depende del plan guardado en el ESP32; revisa la alimentación con un adulto.")
        } finally {
            val saved = try { missionRepository?.getOccurrence(id) }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { null }
            _uiState.value = _uiState.value.copy(servoInProgress = false,
                mission = saved ?: _uiState.value.mission,
                canCheckMealOpening = saved?.missionStatus == "COMPLETED" && saved.feedingStatus == "PLANNED")
        }
    }

    /** Only never-sent openings can be checked again; an unknown physical result stays reserved. */
    fun checkCompletedMealOpening() {
        val state = _uiState.value
        val mission = state.mission ?: return
        if (!state.canCheckMealOpening || state.missionSaving || state.servoInProgress || mission.missionStatus != "COMPLETED") return
        _uiState.value = state.copy(servoInProgress = true, canCheckMealOpening = false)
        viewModelScope.launch { openCompletedMeal(mission.occurrenceId) }
    }

    fun retryMissionSave() {
        if (_uiState.value.quizAnswerError != null) {
            submitQuizAnswer()
            return
        }
        val state = _uiState.value
        val mission = state.mission ?: return
        if (state.quizAnswered && state.quizCorrect == true && !state.missionSaving) {
            persistMissionAnswer(mission.occurrenceId, state.quizScore, completes = state.quizQuestionIndex == state.quizQuestions.lastIndex && state.quizScore == state.quizQuestions.size)
        }
    }

    fun retryQuizAnswer() {
        val state = _uiState.value
        if (state.quizAnswered && state.quizCorrect == false) {
            _uiState.value = state.copy(quizSelectedAnswer = null, quizAnswered = false, quizCorrect = null)
        }
    }

    fun nextQuizQuestion() {
        val state = _uiState.value
        if (!state.missionSaving && state.quizQuestions.isNotEmpty() && state.missionSaveError == null && state.quizAnswered && state.quizCorrect == true && state.quizQuestionIndex < state.quizQuestions.lastIndex) {
            quizAdvanceJob?.cancel()
            _uiState.value = state.copy(
                quizQuestionIndex = state.quizQuestionIndex + 1,
                quizSelectedAnswer = null,
                quizAnswered = false,
                quizCorrect = null
            )
        }
    }

    fun restartQuiz() {
        if (_uiState.value.servoInProgress || _uiState.value.missionSaving || _uiState.value.quizAnswerSaving) return
        quizAdvanceJob?.cancel()
        quizJob?.cancel()
        _uiState.value = _uiState.value.copy(quizQuestions = emptyList(), quizPrepared = false, quizQuestionIndex = 0, quizSelectedAnswer = null, quizAnswered = false, quizCorrect = null, quizScore = 0, mission = null, isGeneratingQuiz = false, quizGenerationError = null, servoNotice = null, canCheckMealOpening = false, missionSaveError = null, quizNotice = null)
        startRandomQuiz()
    }

    fun prepareQuiz(force: Boolean = false) {
        val state = _uiState.value
        if (!force && (state.quizPrepared || state.isGeneratingQuiz)) return
        startFreeQuiz(false)
    }

    fun startRandomQuiz() = startFreeQuiz(true)

    private fun startFreeQuiz(fresh: Boolean) {
        val current = _uiState.value
        if (current.isGeneratingQuiz || current.servoInProgress || current.missionSaving || current.quizAnswerSaving) return
        quizAdvanceJob?.cancel()
        freeQuizId = java.util.UUID.randomUUID().toString()
        _uiState.value = current.copy(
            quizQuestions = emptyList(),
            quizPrepared = false,
            isGeneratingQuiz = true,
            quizGenerationError = null,
            quizAnswerError = null,
            quizQuestionIndex = 0,
            quizSelectedAnswer = null,
            quizAnswered = false,
            quizCorrect = null,
            quizScore = 0,
            mission = null,
            canCheckMealOpening = false,
            canCheckFreeOpening = false,
            freeQuizPortionLevel = null,
            quizNotice = null,
            servoNotice = null,
            missionSaveError = null
        )
        quizJob = viewModelScope.launch {
            try {
                val generated = repository.generateCareQuizFor("free", fresh)
                if (generated.size != careQuizQuestions.size) {
                    throw OllamaChatException("No se pudieron preparar cinco preguntas válidas. Inténtalo de nuevo.")
                }
                freeQuizId = generated.first().learnAttemptId ?: freeQuizId
                _uiState.value = _uiState.value.copy(
                    quizQuestions = generated.map { CareQuizQuestion(it.topic, it.prompt, it.options, it.correctAnswer, it.explanation, it) },
                    quizQuestionIndex = generated.takeWhile { it.answeredCorrectly }.size.coerceAtMost(generated.lastIndex),
                    quizScore = generated.takeWhile { it.answeredCorrectly }.size.coerceAtMost(generated.lastIndex),
                    quizPrepared = true,
                    isGeneratingQuiz = false,
                    quizGenerationError = null
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: OllamaChatException) {
                _uiState.value = _uiState.value.copy(
                    isGeneratingQuiz = false,
                    quizGenerationError = exception.userMessage
                )
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(
                    isGeneratingQuiz = false,
                    quizGenerationError = "No se pudo preparar el reto. Inténtalo de nuevo."
                )
            }
        }
    }

    fun retryQuizPreparation() {
        val mission = _uiState.value.mission
        if (mission == null) {
            startFreeQuiz(false)
            return
        }
        val current = _uiState.value
        if (current.isGeneratingQuiz || current.servoInProgress || current.missionSaving || current.quizAnswerSaving) return
        _uiState.value = current.copy(isGeneratingQuiz = true, quizGenerationError = null, quizQuestions = emptyList())
        quizJob = viewModelScope.launch {
            try {
                val (restored, questions) = prepareMissionQuestions(mission)
                val latest = _uiState.value
                if (latest.mission?.occurrenceId == mission.occurrenceId) {
                    _uiState.value = latest.copy(
                        mission = restored,
                        quizScore = restored.correctAnswers,
                        quizQuestions = questions.map { CareQuizQuestion(it.topic, it.prompt, it.options, it.correctAnswer, it.explanation, it) },
                        quizQuestionIndex = if (restored.missionStatus == "COMPLETED") questions.lastIndex else restored.correctAnswers.coerceIn(0, questions.lastIndex),
                        quizPrepared = true,
                        quizAnswered = restored.missionStatus == "COMPLETED",
                        quizCorrect = if (restored.missionStatus == "COMPLETED") true else null,
                        quizGenerationError = null,
                        isGeneratingQuiz = false
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: OllamaChatException) {
                _uiState.value = _uiState.value.copy(isGeneratingQuiz = false, quizGenerationError = exception.userMessage)
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(isGeneratingQuiz = false, quizGenerationError = "No se pudo preparar este reto. Inténtalo otra vez.")
            }
        }
    }

    private suspend fun prepareMissionQuestions(mission: FeedingOccurrenceEntity): Pair<FeedingOccurrenceEntity, List<OllamaQuizQuestion>> {
        val decoded = mission.questionsSnapshot?.let { runCatching { MissionQuestions.decode(it) }.getOrNull() }
        if (decoded != null) {
            // A process can stop after saving answer five but before awarding points.
            val restored = if (mission.correctAnswers == decoded.size && mission.missionStatus != "COMPLETED") {
                val missions = checkNotNull(missionRepository)
                missions.completeMission(mission.occurrenceId, mission.correctAnswers)
                openCompletedMeal(mission.occurrenceId)
                checkNotNull(missions.getOccurrence(mission.occurrenceId))
            } else mission
            return restored to decoded
        }
        val questions = repository.generateCareQuizFor("meal:${mission.occurrenceId}")
        val encoded = MissionQuestions.encode(questions)
        if (mission.missionStatus == "COMPLETED") return mission to questions
        val saved = checkNotNull(missionRepository).saveQuestions(mission.occurrenceId, mission.questionsSnapshot, encoded)
        return saved to MissionQuestions.decode(checkNotNull(saved.questionsSnapshot))
    }

    fun updateQuestion(value: String) {
        _uiState.value = _uiState.value.copy(question = value, errorMessage = null)
    }

    fun sendQuestion() {
        val current = _uiState.value
        val question = current.question.trim()
        if (current.isResponding || question.isEmpty()) return

        val conversation = (current.messages + OllamaChatMessage(role = "user", content = question)).takeLast(99)
        _uiState.value = current.copy(
            question = "",
            messages = conversation,
            isResponding = true,
            errorMessage = null
        )
        requestResponse(conversation)
    }

    fun retryLastQuestion() {
        val current = _uiState.value
        if (current.isResponding || current.messages.lastOrNull()?.role != "user") return
        _uiState.value = current.copy(isResponding = true, errorMessage = null)
        requestResponse(current.messages)
    }

    private fun requestResponse(conversation: List<OllamaChatMessage>) {
        viewModelScope.launch {
            try {
                val answer = normalizeTutorAnswer(repository.sendConversation(conversation))
                if (answer.isEmpty()) throw OllamaChatException("Ollama devolvió una respuesta vacía. Inténtalo de nuevo.")
                _uiState.value = _uiState.value.copy(
                    messages = _uiState.value.messages + OllamaChatMessage(role = "assistant", content = answer),
                    isResponding = false,
                    errorMessage = null
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: OllamaChatException) {
                _uiState.value = _uiState.value.copy(isResponding = false, errorMessage = exception.userMessage)
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    isResponding = false,
                    errorMessage = "No se pudo obtener una respuesta. Comprueba la conexión con Ollama e inténtalo de nuevo."
                )
            }
        }
    }

    private fun normalizeTutorAnswer(answer: String): String = answer.trim()
        .replace(Regex("\\*{1,2}([^*]+)\\*{1,2}")) { it.groupValues[1] }
        .replace(Regex("(?m)^\\s{0,3}#{1,6}\\s*"), "")
        .replace(Regex("(?m)^\\s*[-+]\\s+"), "")
}
