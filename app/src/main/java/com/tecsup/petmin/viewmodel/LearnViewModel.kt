package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.petmin.data.ollama.OllamaChatException
import com.tecsup.petmin.data.ollama.OllamaChatMessage
import com.tecsup.petmin.data.ollama.OllamaChatRepository
import com.tecsup.petmin.data.ollama.OllamaQuizQuestion
import com.tecsup.petmin.data.FeedingMissionRepository
import com.tecsup.petmin.data.FeedingOccurrenceEntity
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
    val quizScore: Int = 0,
    val mission: FeedingOccurrenceEntity? = null,
    val completedMissions: Int = 0,
    val totalPoints: Int = 0,
    val missionSaving: Boolean = false,
    val servoInProgress: Boolean = false,
    val servoNotice: String? = null,
    val missionSaveError: String? = null
)

data class CareQuizQuestion(
    val topic: String,
    val prompt: String,
    val options: List<String>,
    val correctAnswer: Int,
    val explanation: String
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
    private val mealServoRepository: com.tecsup.petmin.data.MealServoRepository? = null
) : ViewModel() {
    private val _uiState = MutableStateFlow(LearnUiState())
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
            viewModelScope.launch { missions.observeCompletedCount().collect { _uiState.value = _uiState.value.copy(completedMissions = it) } }
            viewModelScope.launch { missions.observeTotalPoints().collect { _uiState.value = _uiState.value.copy(totalPoints = it) } }
        }
    }

    fun startMission(scheduleId: Long, scheduledAtEpochMillis: Long, amountGrams: Int) {
        val missions = missionRepository ?: return
        if (_uiState.value.servoInProgress || _uiState.value.missionSaving || _uiState.value.isGeneratingQuiz) return
        if (scheduledAtEpochMillis > System.currentTimeMillis()) return
        val occurrenceId = FeedingOccurrenceEntity.idFor(scheduleId, scheduledAtEpochMillis)
        _uiState.value = _uiState.value.copy(missionSaving = true, isGeneratingQuiz = true, quizGenerationError = null)
        viewModelScope.launch {
            var missionCreated = false
            var createdMission: FeedingOccurrenceEntity? = null
            try {
                val mission = missions.startMission(FeedingOccurrenceEntity(
                    occurrenceId = occurrenceId,
                    scheduleId = scheduleId,
                    scheduledAtEpochMillis = scheduledAtEpochMillis,
                    amountGrams = amountGrams
                ))
                missionCreated = true
                createdMission = mission
                val questions = repository.generateCareQuiz()
                if (questions.size != careQuizQuestions.size) {
                    throw OllamaChatException("No se pudieron preparar cinco preguntas válidas para este reto.")
                }
                _uiState.value = _uiState.value.copy(
                    mission = mission,
                    quizQuestions = questions.map { CareQuizQuestion(it.topic, it.prompt, it.options, it.correctAnswer, it.explanation) },
                    quizPrepared = true,
                    isGeneratingQuiz = false,
                    quizGenerationError = null,
                    servoNotice = null,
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
        if (state.quizQuestions.isNotEmpty() && !state.isGeneratingQuiz && !state.quizAnswered && !state.missionSaving && answer in currentQuizQuestion.options.indices) {
            _uiState.value = state.copy(quizSelectedAnswer = answer)
        }
    }

    fun submitQuizAnswer() {
        val state = _uiState.value
        val answer = state.quizSelectedAnswer ?: return
        if (state.quizQuestions.isEmpty() || state.isGeneratingQuiz || state.quizAnswered || state.missionSaving || state.servoInProgress) return
        val correct = answer == currentQuizQuestion.correctAnswer
        _uiState.value = state.copy(
            quizAnswered = true,
            quizCorrect = correct,
            quizScore = state.quizScore + if (correct) 1 else 0
        )
        if (correct && state.mission != null) {
            persistMissionAnswer(state.mission.occurrenceId, state.quizScore + 1, state.quizQuestionIndex == state.quizQuestions.lastIndex)
        }
    }

    private fun persistMissionAnswer(occurrenceId: String, correctAnswers: Int, completes: Boolean) {
        val missions = missionRepository ?: return
        if (_uiState.value.missionSaving) return
        _uiState.value = _uiState.value.copy(missionSaving = true)
        viewModelScope.launch {
            try {
                missions.recordCorrectAnswer(occurrenceId, correctAnswers)
                val newlyCompleted = completes && missions.completeMission(occurrenceId, correctAnswers)
                val savedMission = missions.getOccurrence(occurrenceId)
                val current = _uiState.value
                if (current.mission?.occurrenceId == occurrenceId) {
                    _uiState.value = current.copy(mission = savedMission ?: current.mission, missionSaveError = null)
                }
                if (newlyCompleted && mealServoRepository != null) {
                    _uiState.value = _uiState.value.copy(servoInProgress = true, servoNotice = "Solicitando apertura al ESP32…")
                    try {
                        val notice = mealServoRepository.openForCompletedMission(occurrenceId)
                        _uiState.value = _uiState.value.copy(servoNotice = notice)
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) {
                        _uiState.value = _uiState.value.copy(servoNotice = "No se pudo verificar el resultado de apertura. No se repetirá automáticamente.")
                    } finally { _uiState.value = _uiState.value.copy(servoInProgress = false) }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                _uiState.value = _uiState.value.copy(missionSaveError = "La respuesta fue correcta, pero no se pudo guardar la misión.")
            } finally { _uiState.value = _uiState.value.copy(missionSaving = false) }
        }
    }

    fun retryMissionSave() {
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
            _uiState.value = state.copy(
                quizQuestionIndex = state.quizQuestionIndex + 1,
                quizSelectedAnswer = null,
                quizAnswered = false,
                quizCorrect = null
            )
        }
    }

    fun restartQuiz() {
        if (_uiState.value.servoInProgress || _uiState.value.missionSaving) return
        _uiState.value = _uiState.value.copy(quizQuestions = careQuizQuestions, quizPrepared = false, quizQuestionIndex = 0, quizSelectedAnswer = null, quizAnswered = false, quizCorrect = null, quizScore = 0, mission = null, isGeneratingQuiz = false, quizGenerationError = null, servoNotice = null, missionSaveError = null)
    }

    fun prepareQuiz(force: Boolean = false) {
        val state = _uiState.value
        if (!force && (state.quizPrepared || state.isGeneratingQuiz)) return
        startRandomQuiz()
    }

    fun startRandomQuiz() {
        val current = _uiState.value
        if (current.isGeneratingQuiz || current.servoInProgress || current.missionSaving) return
        _uiState.value = current.copy(
            quizQuestions = emptyList(),
            quizPrepared = false,
            isGeneratingQuiz = true,
            quizGenerationError = null,
            quizQuestionIndex = 0,
            quizSelectedAnswer = null,
            quizAnswered = false,
            quizCorrect = null,
            quizScore = 0,
            mission = null,
            servoNotice = null,
            missionSaveError = null
        )
        viewModelScope.launch {
            try {
                val generated = repository.generateCareQuiz()
                if (generated.size != careQuizQuestions.size) {
                    throw OllamaChatException("No se pudieron preparar cinco preguntas válidas. Inténtalo de nuevo.")
                }
                _uiState.value = _uiState.value.copy(
                    quizQuestions = generated.map { CareQuizQuestion(it.topic, it.prompt, it.options, it.correctAnswer, it.explanation) },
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
            startRandomQuiz()
            return
        }
        val current = _uiState.value
        if (current.isGeneratingQuiz || current.servoInProgress || current.missionSaving) return
        _uiState.value = current.copy(isGeneratingQuiz = true, quizGenerationError = null, quizQuestions = emptyList())
        viewModelScope.launch {
            try {
                val questions = repository.generateCareQuiz()
                if (questions.size != careQuizQuestions.size) throw OllamaChatException("No se pudieron preparar cinco preguntas válidas para este reto.")
                val latest = _uiState.value
                if (latest.mission?.occurrenceId == mission.occurrenceId) {
                    _uiState.value = latest.copy(
                        quizQuestions = questions.map { CareQuizQuestion(it.topic, it.prompt, it.options, it.correctAnswer, it.explanation) },
                        quizQuestionIndex = if (mission.missionStatus == "COMPLETED") questions.lastIndex else mission.correctAnswers.coerceIn(0, questions.lastIndex),
                        quizPrepared = true,
                        quizAnswered = mission.missionStatus == "COMPLETED",
                        quizCorrect = if (mission.missionStatus == "COMPLETED") true else null,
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

    fun updateQuestion(value: String) {
        _uiState.value = _uiState.value.copy(question = value, errorMessage = null)
    }

    fun sendQuestion() {
        val current = _uiState.value
        val question = current.question.trim()
        if (current.isResponding || question.isEmpty()) return

        val conversation = current.messages + OllamaChatMessage(role = "user", content = question)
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
