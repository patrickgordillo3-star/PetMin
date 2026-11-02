package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.petmin.data.ollama.OllamaChatException
import com.tecsup.petmin.data.ollama.OllamaChatMessage
import com.tecsup.petmin.data.ollama.OllamaChatRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LearnUiState(
    val question: String = "",
    val messages: List<OllamaChatMessage> = emptyList(),
    val isResponding: Boolean = false,
    val errorMessage: String? = null
)

class LearnViewModel(private val repository: OllamaChatRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(LearnUiState())
    val uiState: StateFlow<LearnUiState> = _uiState.asStateFlow()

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
