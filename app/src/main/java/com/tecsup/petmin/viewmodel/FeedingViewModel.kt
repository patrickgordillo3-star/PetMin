package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.FeedingScheduleValidation
import com.tecsup.petmin.data.FeedingScheduleValidator
import com.tecsup.petmin.data.PetMinRepository
import com.tecsup.petmin.data.FeedingReminderScheduler
import com.tecsup.petmin.data.NoOpFeedingReminderScheduler
import com.tecsup.petmin.data.FeedingMissionRepository
import com.tecsup.petmin.data.FeedingOccurrenceEntity
import com.tecsup.petmin.data.DayOfWeekMask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class FeedingUiState(
    val isLoading: Boolean = true,
    val schedules: List<FeedingScheduleEntity> = emptyList(),
    val name: String = "Comida",
    val time: String = "",
    val amountGrams: String = "",
    val selectedWeekdays: Set<Int> = (1..7).toSet(),
    val editingId: Long? = null,
    val errorMessage: String? = null,
    val noticeMessage: String? = null,
    val missionHistory: List<FeedingOccurrenceEntity> = emptyList()
)

class FeedingViewModel(
    private val repository: PetMinRepository,
    private val reminderScheduler: FeedingReminderScheduler = NoOpFeedingReminderScheduler,
    private val missionRepository: FeedingMissionRepository? = null
) : ViewModel() {
    private val _uiState = MutableStateFlow(FeedingUiState())
    val uiState: StateFlow<FeedingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeFeedingSchedules().collect { schedules ->
                _uiState.value = _uiState.value.copy(isLoading = false, schedules = schedules)
            }
        }
        missionRepository?.let { missions ->
            viewModelScope.launch { missions.observeAllOccurrences().collect { rows -> _uiState.value = _uiState.value.copy(missionHistory = rows) } }
        }
    }

    fun updateName(value: String) = updateDraft { copy(name = value, errorMessage = null, noticeMessage = null) }
    fun updateTime(value: String) = updateDraft { copy(time = value, errorMessage = null, noticeMessage = null) }
    fun updateAmount(value: String) = updateDraft { copy(amountGrams = value, errorMessage = null, noticeMessage = null) }
    fun toggleWeekday(day: Int) {
        if (day !in 1..7) return
        val selected = _uiState.value.selectedWeekdays.toMutableSet()
        if (day in selected) selected.remove(day) else selected.add(day)
        _uiState.value = _uiState.value.copy(selectedWeekdays = selected, errorMessage = null, noticeMessage = null)
    }

    fun beginEditing(schedule: FeedingScheduleEntity) {
        val hours = schedule.timeMinutes / 60
        val minutes = schedule.timeMinutes % 60
        _uiState.value = _uiState.value.copy(
            time = "%02d:%02d".format(hours, minutes),
            name = schedule.name,
            amountGrams = schedule.amountGrams.toString(),
            selectedWeekdays = DayOfWeekMask.toDays(schedule.daysOfWeekMask),
            editingId = schedule.id,
            errorMessage = null,
            noticeMessage = null
        )
    }

    fun cancelEditing() {
        _uiState.value = _uiState.value.copy(name = "Comida", time = "", amountGrams = "", selectedWeekdays = (1..7).toSet(), editingId = null, errorMessage = null, noticeMessage = null)
    }

    fun saveSchedule() {
        val current = _uiState.value
        val selectedMask = DayOfWeekMask.fromDays(current.selectedWeekdays)
        when (val validation = FeedingScheduleValidator.validate(current.name, current.time, current.amountGrams, selectedMask)) {
            is FeedingScheduleValidation.Invalid -> _uiState.value = current.copy(errorMessage = validation.message, noticeMessage = null)
            is FeedingScheduleValidation.Valid -> {
                val duplicate = current.schedules.any {
                    it.id != current.editingId && it.isActive && it.timeMinutes == validation.timeMinutes &&
                        (it.daysOfWeekMask and validation.daysOfWeekMask) != 0
                }
                if (duplicate) {
                    _uiState.value = current.copy(errorMessage = "Ya hay una comida activa a esa hora en al menos uno de los días seleccionados.", noticeMessage = null)
                    return
                }
                viewModelScope.launch {
                    runCatching {
                        val previous = current.editingId?.let { id -> current.schedules.firstOrNull { it.id == id } }
                        val petId = repository.observePetProfile().first()?.id
                        val schedule = previous?.copy(
                            timeMinutes = validation.timeMinutes,
                            amountGrams = validation.amountGrams,
                            name = validation.name,
                            daysOfWeekMask = validation.daysOfWeekMask,
                            updatedAtEpochMillis = System.currentTimeMillis()
                        ) ?: FeedingScheduleEntity(
                            timeMinutes = validation.timeMinutes,
                            amountGrams = validation.amountGrams,
                            petId = petId,
                            name = validation.name,
                            daysOfWeekMask = validation.daysOfWeekMask
                        )
                        repository.saveFeedingSchedule(schedule)
                    }.onSuccess { saved ->
                        val reminderScheduled = if (saved.isActive) reminderScheduler.schedule(saved) else true
                        _uiState.value = _uiState.value.copy(
                            time = "",
                            name = "Comida",
                            amountGrams = "",
                            selectedWeekdays = (1..7).toSet(),
                            editingId = null,
                            errorMessage = null,
                            noticeMessage = if (!reminderScheduled && saved.isActive)
                                "Rutina guardada. Activa las notificaciones para recibir el aviso educativo. No controla el dispensador."
                            else "Rutina guardada. Aviso educativo programado; no controla el dispensador."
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
                    reminderScheduler.cancel(schedule.id)
                    if (_uiState.value.editingId == schedule.id) cancelEditing()
                    _uiState.value = _uiState.value.copy(noticeMessage = "Horario eliminado.", errorMessage = null)
                }
                .onFailure { _uiState.value = _uiState.value.copy(errorMessage = "No se pudo eliminar el horario.", noticeMessage = null) }
        }
    }

    fun setScheduleActive(schedule: FeedingScheduleEntity, active: Boolean) {
        if (active && currentSchedulesConflict(schedule)) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "No se puede activar: otra comida activa usa esa hora en alguno de esos días.",
                noticeMessage = null
            )
            return
        }
        viewModelScope.launch {
            runCatching { repository.setFeedingScheduleActive(schedule, active) }
                .onSuccess {
                    val updated = schedule.copy(isActive = active)
                    val scheduled = if (active) reminderScheduler.schedule(updated) else { reminderScheduler.cancel(schedule.id); true }
                    _uiState.value = _uiState.value.copy(
                        noticeMessage = when {
                            !active -> "Rutina pausada; se canceló su aviso."
                            !scheduled -> "Rutina activada, pero el aviso requiere permiso de notificaciones."
                            else -> "Rutina activada."
                        },
                        errorMessage = null
                    )
                }
                .onFailure { _uiState.value = _uiState.value.copy(errorMessage = "No se pudo actualizar la rutina.", noticeMessage = null) }
        }
    }

    private fun currentSchedulesConflict(schedule: FeedingScheduleEntity): Boolean = _uiState.value.schedules.any {
        it.id != schedule.id && it.isActive && it.timeMinutes == schedule.timeMinutes &&
            (it.daysOfWeekMask and schedule.daysOfWeekMask) != 0
    }

    fun rescheduleReminders() {
        viewModelScope.launch {
            _uiState.value.schedules.filter { it.isActive }.forEach { schedule -> reminderScheduler.schedule(schedule) }
        }
    }

    fun notificationPermissionDenied() {
        _uiState.value = _uiState.value.copy(
            noticeMessage = "Android no concedió el permiso. Los horarios siguen guardados, pero los avisos educativos están desactivados.",
            errorMessage = null
        )
    }

    private inline fun updateDraft(transform: FeedingUiState.() -> FeedingUiState) {
        _uiState.value = _uiState.value.transform()
    }
}
