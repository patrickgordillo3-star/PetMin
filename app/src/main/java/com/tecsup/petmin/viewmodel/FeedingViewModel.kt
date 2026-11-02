package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.FeedingScheduleValidation
import com.tecsup.petmin.data.FeedingScheduleValidator
import com.tecsup.petmin.data.PetMinRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FeedingUiState(
    val isLoading: Boolean = true,
    val schedules: List<FeedingScheduleEntity> = emptyList(),
    val time: String = "",
    val amountGrams: String = "",
    val editingId: Long? = null,
    val errorMessage: String? = null,
    val noticeMessage: String? = null
)

class FeedingViewModel(private val repository: PetMinRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(FeedingUiState())
    val uiState: StateFlow<FeedingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeFeedingSchedules().collect { schedules ->
                _uiState.value = _uiState.value.copy(isLoading = false, schedules = schedules)
            }
        }
    }

    fun updateTime(value: String) = updateDraft { copy(time = value, errorMessage = null, noticeMessage = null) }
    fun updateAmount(value: String) = updateDraft { copy(amountGrams = value, errorMessage = null, noticeMessage = null) }

    fun beginEditing(schedule: FeedingScheduleEntity) {
        val hours = schedule.timeMinutes / 60
        val minutes = schedule.timeMinutes % 60
        _uiState.value = _uiState.value.copy(
            time = "%02d:%02d".format(hours, minutes),
            amountGrams = schedule.amountGrams.toString(),
            editingId = schedule.id,
            errorMessage = null,
            noticeMessage = null
        )
    }

    fun cancelEditing() {
        _uiState.value = _uiState.value.copy(time = "", amountGrams = "", editingId = null, errorMessage = null, noticeMessage = null)
    }

    fun saveSchedule() {
        val current = _uiState.value
        when (val validation = FeedingScheduleValidator.validate(current.time, current.amountGrams)) {
            is FeedingScheduleValidation.Invalid -> _uiState.value = current.copy(errorMessage = validation.message, noticeMessage = null)
            is FeedingScheduleValidation.Valid -> {
                val duplicate = current.schedules.any { it.id != current.editingId && it.timeMinutes == validation.timeMinutes }
                if (duplicate) {
                    _uiState.value = current.copy(errorMessage = "Ya existe un horario a esa hora.", noticeMessage = null)
                    return
                }
                viewModelScope.launch {
                    runCatching {
                        repository.saveFeedingSchedule(
                            FeedingScheduleEntity(
                                id = current.editingId ?: 0,
                                timeMinutes = validation.timeMinutes,
                                amountGrams = validation.amountGrams
                            )
                        )
                    }.onSuccess {
                        _uiState.value = _uiState.value.copy(
                            time = "",
                            amountGrams = "",
                            editingId = null,
                            errorMessage = null,
                            noticeMessage = "Horario guardado localmente. No controla el dispensador."
                        )
                    }.onFailure {
                        _uiState.value = _uiState.value.copy(errorMessage = "No se pudo guardar el horario.", noticeMessage = null)
                    }
                }
            }
        }
    }

    fun deleteSchedule(schedule: FeedingScheduleEntity) {
        viewModelScope.launch {
            runCatching { repository.deleteFeedingSchedule(schedule) }
                .onSuccess {
                    if (_uiState.value.editingId == schedule.id) cancelEditing()
                    _uiState.value = _uiState.value.copy(noticeMessage = "Horario eliminado.", errorMessage = null)
                }
                .onFailure { _uiState.value = _uiState.value.copy(errorMessage = "No se pudo eliminar el horario.", noticeMessage = null) }
        }
    }

    private inline fun updateDraft(transform: FeedingUiState.() -> FeedingUiState) {
        _uiState.value = _uiState.value.transform()
    }
}
