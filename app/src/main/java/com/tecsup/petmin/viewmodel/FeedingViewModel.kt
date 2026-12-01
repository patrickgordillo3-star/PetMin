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
import com.tecsup.petmin.data.FeedingCalendarPlanner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class FeedingUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val loadErrorMessage: String? = null,
    val historyErrorMessage: String? = null,
    val schedules: List<FeedingScheduleEntity> = emptyList(),
    val name: String = "Comida",
    val time: String = "",
    val amountGrams: String = "",
    val portionLevel: Int? = null,
    val notificationLeadMinutes: Int = 30,
    val selectedWeekdays: Set<Int> = setOf(FeedingCalendarPlanner.isoWeekday(FeedingCalendarPlanner.today())),
    val selectedDateEpochDay: Long = FeedingCalendarPlanner.today(),
    val displayedMonthEpochDay: Long = FeedingCalendarPlanner.startOfMonth(FeedingCalendarPlanner.today()),
    val draftDateEpochDay: Long = FeedingCalendarPlanner.today(),
    val endDateEpochDay: Long? = null,
    val isOneTime: Boolean = false,
    val draftIsActive: Boolean = true,
    val isFormOpen: Boolean = false,
    val isPlanOpen: Boolean = false,
    val planMode: FeedingPlanMode? = null,
    val planMeals: List<FeedingPlanMealDraft> = emptyList(),
    val planErrorMessage: String? = null,
    val planNoticeMessage: String? = null,
    val isPlanSaving: Boolean = false,
    val editingId: Long? = null,
    val errorMessage: String? = null,
    val noticeMessage: String? = null,
    val missionHistory: List<FeedingOccurrenceEntity> = emptyList()
)

enum class FeedingPlanMode { CHOOSE_COUNT, EXISTING, EDIT }

data class FeedingPlanMealDraft(
    val draftId: Long,
    val scheduleId: Long? = null,
    val name: String,
    val time: String = "",
    val amountGrams: String = "",
    val portionLevel: Int? = null,
    val notificationLeadMinutes: Int = 30,
    val isOneTime: Boolean = false,
    val daysOfWeekMask: Int = DayOfWeekMask.ALL_DAYS,
    val startDateEpochDay: Long? = null,
    val endDateEpochDay: Long? = null,
    val isActive: Boolean = true,
    val advancedOpen: Boolean = false
)

class FeedingViewModel(
    private val repository: PetMinRepository,
    private val reminderScheduler: FeedingReminderScheduler = NoOpFeedingReminderScheduler,
    private val missionRepository: FeedingMissionRepository? = null
) : ViewModel() {
    private var schedulesJob: Job? = null
    private var historyJob: Job? = null
    private var nextPlanDraftId = 1L
    private val _uiState = MutableStateFlow(FeedingUiState())
    val uiState: StateFlow<FeedingUiState> = _uiState.asStateFlow()

    /** Opens the simplified plan flow used by the primary “Nueva comida” action. */
    fun beginMealPlan() {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        val current = _uiState.value
        _uiState.value = current.copy(
            isPlanOpen = true,
            planMode = if (current.schedules.isEmpty()) FeedingPlanMode.CHOOSE_COUNT else FeedingPlanMode.EXISTING,
            planMeals = emptyList(),
            planErrorMessage = null,
            planNoticeMessage = null,
            isPlanSaving = false
        )
    }

    fun chooseMealCount(count: Int) {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        if (count !in 2..3) return
        _uiState.value = _uiState.value.copy(
            planMode = FeedingPlanMode.EDIT,
            planMeals = (0 until count).map { newPlanDraft(it) },
            planErrorMessage = null
        )
    }

    suspend fun challengeFor(scheduleId: Long, scheduledAt: Long, now: Long = System.currentTimeMillis()): com.tecsup.petmin.data.ScheduledMeal? = try {
        com.tecsup.petmin.data.MealMissionPolicy.challengeMeals(repository.observeFeedingSchedules().first(), now)
            .firstOrNull { it.schedule.id == scheduleId && it.scheduledAtEpochMillis == scheduledAt }
    } catch (e: CancellationException) { throw e }
    catch (_: Exception) {
        _uiState.value = _uiState.value.copy(loadErrorMessage = "No se pudieron consultar los horarios guardados.")
        null
    }

    fun dueMeal(now: Long = System.currentTimeMillis()): com.tecsup.petmin.data.ScheduledMeal? {
        val state = _uiState.value
        if (state.isLoading || state.loadErrorMessage != null || state.historyErrorMessage != null) return null
        return com.tecsup.petmin.data.MealMissionPolicy.challengeMeals(state.schedules, now).firstOrNull { meal ->
            state.missionHistory.none { it.occurrenceId == FeedingOccurrenceEntity.idFor(meal.schedule.id, meal.scheduledAtEpochMillis) && it.missionStatus == "COMPLETED" }
        }
    }

    fun customizeMealPlan() {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        _uiState.value = _uiState.value.copy(
            planMode = FeedingPlanMode.EDIT,
            planMeals = listOf(newPlanDraft(0)),
            planErrorMessage = null
        )
    }

    fun addMealToPlan() {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        val current = _uiState.value
        val draft = newPlanDraft(nextSuggestedIndex(current.planMeals))
        _uiState.value = current.copy(planMode = FeedingPlanMode.EDIT, planMeals = current.planMeals + draft, planErrorMessage = null)
    }

    fun addMealToExistingPlan() {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        val current = _uiState.value
        val existing = current.schedules.sortedBy { it.timeMinutes }.mapIndexed(::draftFromSchedule)
        val extra = newPlanDraft(nextSuggestedIndex(existing))
        _uiState.value = current.copy(
            planMode = FeedingPlanMode.EDIT,
            planMeals = existing + extra,
            planErrorMessage = null,
            planNoticeMessage = null
        )
    }

    fun editMealPlan() {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        val current = _uiState.value
        _uiState.value = current.copy(
            planMode = FeedingPlanMode.EDIT,
            planMeals = current.schedules.sortedBy { it.timeMinutes }.mapIndexed(::draftFromSchedule),
            planErrorMessage = null,
            planNoticeMessage = null
        )
    }

    fun closeMealPlan() {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        _uiState.value = _uiState.value.copy(
            isPlanOpen = false,
            planMode = null,
            planMeals = emptyList(),
            planErrorMessage = null,
            planNoticeMessage = null,
            isPlanSaving = false
        )
    }

    fun updatePlanMeal(draftId: Long, transform: FeedingPlanMealDraft.() -> FeedingPlanMealDraft) {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        val current = _uiState.value
        _uiState.value = current.copy(
            planMeals = current.planMeals.map { if (it.draftId == draftId) it.transform() else it },
            planErrorMessage = null,
            planNoticeMessage = null
        )
    }

    fun removePlanMeal(draftId: Long) {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        val current = _uiState.value
        if (current.planMeals.size <= 1) return
        _uiState.value = current.copy(planMeals = current.planMeals.filterNot { it.draftId == draftId }, planErrorMessage = null)
    }

    fun saveMealPlan() {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        val current = _uiState.value
        if (current.isLoading || current.loadErrorMessage != null) return
        if (current.planMeals.isEmpty()) {
            _uiState.value = current.copy(planErrorMessage = "Agrega al menos una comida al plan.")
            return
        }
        val validated = mutableListOf<Pair<FeedingPlanMealDraft, FeedingScheduleEntity>>()
        current.planMeals.forEach { draft ->
            if (draft.notificationLeadMinutes !in 0..1440) {
                _uiState.value = current.copy(planErrorMessage = "La anticipación debe estar entre 0 y 1440 minutos.")
                return
            }
            val weekdays = if (draft.isOneTime) {
                draft.startDateEpochDay?.let { DayOfWeekMask.fromDays(setOf(FeedingCalendarPlanner.isoWeekday(it))) } ?: DayOfWeekMask.ALL_DAYS
            } else draft.daysOfWeekMask
            if (draft.isOneTime && draft.startDateEpochDay == null) {
                _uiState.value = current.copy(planErrorMessage = "Elige la fecha de la comida única.")
                return
            }
            if (draft.endDateEpochDay != null && draft.startDateEpochDay != null && draft.endDateEpochDay < draft.startDateEpochDay) {
                _uiState.value = current.copy(planErrorMessage = "La fecha de fin debe ser igual o posterior al inicio de ${draft.name.lowercase()}.")
                return
            }
            when (val result = FeedingScheduleValidator.validate(draft.name, draft.time, draft.amountGrams, weekdays, draft.portionLevel)) {
                is FeedingScheduleValidation.Invalid -> {
                    _uiState.value = current.copy(planErrorMessage = "${draft.name}: ${result.message}")
                    return
                }
                is FeedingScheduleValidation.Valid -> {
                    val previous = draft.scheduleId?.let { id -> current.schedules.firstOrNull { it.id == id } }
                    val schedule = (previous ?: FeedingScheduleEntity(timeMinutes = result.timeMinutes, amountGrams = result.amountGrams)).copy(
                        timeMinutes = result.timeMinutes,
                        amountGrams = result.amountGrams,
                        portionLevel = result.portionLevel,
                        notificationLeadMinutes = draft.notificationLeadMinutes,
                        name = result.name,
                        isActive = draft.isActive,
                        daysOfWeekMask = result.daysOfWeekMask,
                        startDateEpochDay = draft.startDateEpochDay,
                        endDateEpochDay = draft.endDateEpochDay,
                        isOneTime = draft.isOneTime
                    )
                    validated += draft to schedule
                }
            }
        }
        val duplicateTimes = current.planMeals.filter { it.isActive && it.time.isNotBlank() }
            .groupBy { it.time.trim() }.filterValues { it.size > 1 }.keys
        val warning = if (duplicateTimes.isNotEmpty()) {
            "Hay comidas a la misma hora (${duplicateTimes.sorted().joinToString()}). Revisa si es intencional; puedes guardar el plan."
        } else null
        val removedIds = current.schedules.map { it.id }.filter { id -> validated.none { it.second.id == id } }
        _uiState.value = current.copy(isPlanSaving = true, planErrorMessage = null, planNoticeMessage = warning)
        viewModelScope.launch {
            runCatching {
                val petId = repository.observePetProfile().first()?.id
                val schedules = validated.map { (_, schedule) -> if (schedule.id == 0L) schedule.copy(petId = petId) else schedule }
                repository.saveFeedingPlan(schedules, removedIds)
            }.onSuccess { saved ->
                removedIds.forEach(::cancelReminder)
                val remindersAvailable = saved.filter { it.isActive }.map {
                    if (current.schedules.any { old -> old.id == it.id }) cancelReminder(it.id)
                    scheduleReminder(it)
                }.all { it }
                saved.filterNot { it.isActive }.forEach { cancelReminder(it.id) }
                _uiState.value = _uiState.value.copy(
                    isPlanOpen = false,
                    planMode = null,
                    planMeals = emptyList(),
                    isPlanSaving = false,
                    planErrorMessage = null,
                    planNoticeMessage = when {
                        warning != null && !remindersAvailable -> "$warning Activa las notificaciones para recibir avisos educativos."
                        warning != null -> warning
                        !remindersAvailable -> "Plan guardado. Activa las notificaciones para recibir avisos educativos."
                        else -> "Plan guardado. Cada rutina conserva su aviso educativo independiente."
                    }
                )
            }.onFailure {
                if (it is CancellationException) throw it
                _uiState.value = _uiState.value.copy(isPlanSaving = false, planErrorMessage = "No se pudo guardar el plan. No se aplicaron cambios.")
            }
        }
    }

    private fun newPlanDraft(index: Int) = FeedingPlanMealDraft(
        draftId = nextPlanDraftId++,
        name = suggestedMealName(index),
        startDateEpochDay = _uiState.value.selectedDateEpochDay
    )

    private fun draftFromSchedule(index: Int, schedule: FeedingScheduleEntity) = FeedingPlanMealDraft(
        draftId = nextPlanDraftId++,
        scheduleId = schedule.id,
        name = schedule.name,
        time = "%02d:%02d".format(schedule.timeMinutes / 60, schedule.timeMinutes % 60),
        amountGrams = schedule.amountGrams?.toString().orEmpty(),
        portionLevel = schedule.portionLevel,
        notificationLeadMinutes = schedule.notificationLeadMinutes,
        isOneTime = schedule.isOneTime,
        daysOfWeekMask = schedule.daysOfWeekMask,
        startDateEpochDay = schedule.startDateEpochDay,
        endDateEpochDay = schedule.endDateEpochDay,
        isActive = schedule.isActive
    )

    private fun suggestedMealName(index: Int): String = when (index) {
        0 -> "Primera comida"
        1 -> "Segunda comida"
        2 -> "Tercera comida"
        3 -> "Cuarta comida"
        else -> "Comida ${index + 1}"
    }

    private fun nextSuggestedIndex(meals: List<FeedingPlanMealDraft>): Int {
        val names = meals.map { it.name.trim().lowercase() }.toSet()
        var candidate = meals.size
        while (suggestedMealName(candidate).lowercase() in names) candidate++
        return candidate
    }

    init { observeData() }

    fun retryLoading() {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        _uiState.value = _uiState.value.copy(isLoading = true, loadErrorMessage = null, historyErrorMessage = null)
        observeData()
    }

    private fun observeData() {
        schedulesJob?.cancel()
        schedulesJob = viewModelScope.launch {
            flow { emitAll(repository.observeFeedingSchedules()) }
                .catch { _uiState.value = _uiState.value.copy(isLoading = false, loadErrorMessage = "No se pudieron cargar los horarios. Inténtalo de nuevo.") }
                .collect { schedules ->
                    val current = _uiState.value
                    _uiState.value = current.copy(isLoading = false, loadErrorMessage = null, schedules = schedules,
                        planMode = if (current.isPlanOpen && current.planMode == FeedingPlanMode.CHOOSE_COUNT && schedules.isNotEmpty()) FeedingPlanMode.EXISTING else current.planMode)
                }
        }
        historyJob?.cancel()
        missionRepository?.let { missions ->
            historyJob = viewModelScope.launch {
                val dismissedReminders = mutableSetOf<String>()
                flow { emitAll(missions.observeAllOccurrences()) }
                    .catch { _uiState.value = _uiState.value.copy(historyErrorMessage = "No se pudo cargar el progreso de los retos.") }
                    .collect { rows ->
                        _uiState.value = _uiState.value.copy(missionHistory = rows, historyErrorMessage = null)
                        rows.filter { it.missionStatus == "COMPLETED" }.forEach {
                            val key = "${it.occurrenceId}:${it.scheduledAtEpochMillis}"
                            if (key !in dismissedReminders && runCatching {
                                reminderScheduler.dismissOccurrence(it.scheduleId, it.scheduledAtEpochMillis)
                            }.isSuccess) dismissedReminders += key
                        }
                    }
            }
        }
    }

    fun updateName(value: String) = updateDraft { copy(name = value, errorMessage = null, noticeMessage = null) }
    fun updateTime(value: String) = updateDraft { copy(time = value, errorMessage = null, noticeMessage = null) }
    fun updateAmount(value: String) = updateDraft { copy(amountGrams = value, portionLevel = null, errorMessage = null, noticeMessage = null) }
    fun updateChallengeAdvance(value: Int) {
        if (value in 0..1440) updateDraft { copy(notificationLeadMinutes = value, errorMessage = null) }
    }
    fun updatePortion(value: Int) = updateDraft { copy(portionLevel = value, amountGrams = "", errorMessage = null, noticeMessage = null) }
    fun selectCalendarDate(epochDay: Long) {
        _uiState.value = _uiState.value.copy(selectedDateEpochDay = epochDay, displayedMonthEpochDay = FeedingCalendarPlanner.startOfMonth(epochDay))
    }
    fun moveCalendarMonth(months: Int) {
        _uiState.value = _uiState.value.copy(displayedMonthEpochDay = FeedingCalendarPlanner.addMonths(_uiState.value.displayedMonthEpochDay, months))
    }
    fun showCurrentMonth() {
        val today = FeedingCalendarPlanner.today()
        _uiState.value = _uiState.value.copy(selectedDateEpochDay = today, displayedMonthEpochDay = FeedingCalendarPlanner.startOfMonth(today))
    }
    fun beginNewSchedule() {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        val selectedDate = _uiState.value.selectedDateEpochDay
        _uiState.value = _uiState.value.copy(
            name = "Comida", time = "", amountGrams = "", portionLevel = null, notificationLeadMinutes = 30, selectedWeekdays = setOf(FeedingCalendarPlanner.isoWeekday(selectedDate)),
            draftDateEpochDay = selectedDate, endDateEpochDay = null, isOneTime = false, draftIsActive = true,
            editingId = null, isFormOpen = true, errorMessage = null, noticeMessage = null
        )
    }
    fun updateDraftDate(epochDay: Long) = updateDraft {
        copy(draftDateEpochDay = epochDay, selectedDateEpochDay = epochDay, displayedMonthEpochDay = FeedingCalendarPlanner.startOfMonth(epochDay), errorMessage = null)
    }
    fun updateEndDate(epochDay: Long?) = updateDraft { copy(endDateEpochDay = epochDay, errorMessage = null) }
    fun updateOneTime(value: Boolean) = updateDraft { copy(isOneTime = value, endDateEpochDay = if (value) null else endDateEpochDay, errorMessage = null) }
    fun updateDraftActive(value: Boolean) = updateDraft { copy(draftIsActive = value, errorMessage = null) }
    fun toggleWeekday(day: Int) {
        if (day !in 1..7) return
        val selected = _uiState.value.selectedWeekdays.toMutableSet()
        if (day in selected) selected.remove(day) else selected.add(day)
        _uiState.value = _uiState.value.copy(selectedWeekdays = selected, errorMessage = null, noticeMessage = null)
    }

    fun beginEditing(schedule: FeedingScheduleEntity) {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        val hours = schedule.timeMinutes / 60
        val minutes = schedule.timeMinutes % 60
        _uiState.value = _uiState.value.copy(
            time = "%02d:%02d".format(hours, minutes),
            name = schedule.name,
            amountGrams = schedule.amountGrams?.toString().orEmpty(),
            portionLevel = schedule.portionLevel,
            notificationLeadMinutes = schedule.notificationLeadMinutes,
            selectedWeekdays = DayOfWeekMask.toDays(schedule.daysOfWeekMask),
            draftDateEpochDay = schedule.startDateEpochDay ?: _uiState.value.selectedDateEpochDay,
            endDateEpochDay = schedule.endDateEpochDay,
            isOneTime = schedule.isOneTime,
            draftIsActive = schedule.isActive,
            editingId = schedule.id,
            isFormOpen = true,
            errorMessage = null,
            noticeMessage = null
        )
    }

    fun cancelEditing() {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        val selectedDate = _uiState.value.selectedDateEpochDay
        _uiState.value = _uiState.value.copy(name = "Comida", time = "", amountGrams = "", portionLevel = null, notificationLeadMinutes = 30, selectedWeekdays = setOf(FeedingCalendarPlanner.isoWeekday(selectedDate)), draftDateEpochDay = selectedDate, endDateEpochDay = null, isOneTime = false, draftIsActive = true, editingId = null, isFormOpen = false, errorMessage = null, noticeMessage = null)
    }

    fun saveSchedule() {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        val current = _uiState.value
        if (current.isLoading || current.loadErrorMessage != null) return
        val selectedMask = DayOfWeekMask.fromDays(current.selectedWeekdays)
        if (current.endDateEpochDay != null && current.endDateEpochDay < current.draftDateEpochDay) {
            _uiState.value = current.copy(errorMessage = "La fecha de fin debe ser igual o posterior al inicio.", noticeMessage = null)
            return
        }
        val effectiveMask = if (current.isOneTime) DayOfWeekMask.fromDays(setOf(FeedingCalendarPlanner.isoWeekday(current.draftDateEpochDay))) else selectedMask
        when (val validation = FeedingScheduleValidator.validate(current.name, current.time, current.amountGrams, effectiveMask, current.portionLevel)) {
            is FeedingScheduleValidation.Invalid -> _uiState.value = current.copy(errorMessage = validation.message, noticeMessage = null)
            is FeedingScheduleValidation.Valid -> {
                _uiState.value = current.copy(isSaving = true, errorMessage = null)
                viewModelScope.launch {
                    runCatching {
                        val previous = current.editingId?.let { id -> current.schedules.firstOrNull { it.id == id } }
                        val petId = repository.observePetProfile().first()?.id
                        val schedule = previous?.copy(
                            timeMinutes = validation.timeMinutes,
                            amountGrams = validation.amountGrams,
                            portionLevel = validation.portionLevel,
                            notificationLeadMinutes = current.notificationLeadMinutes,
                            name = validation.name,
                            daysOfWeekMask = validation.daysOfWeekMask,
                            isActive = current.draftIsActive,
                            startDateEpochDay = current.draftDateEpochDay,
                            endDateEpochDay = current.endDateEpochDay,
                            isOneTime = current.isOneTime,
                            updatedAtEpochMillis = System.currentTimeMillis()
                        ) ?: FeedingScheduleEntity(
                            timeMinutes = validation.timeMinutes,
                            amountGrams = validation.amountGrams,
                            portionLevel = validation.portionLevel,
                            notificationLeadMinutes = current.notificationLeadMinutes,
                            petId = petId,
                            name = validation.name,
                            daysOfWeekMask = validation.daysOfWeekMask,
                            isActive = current.draftIsActive,
                            startDateEpochDay = current.draftDateEpochDay,
                            endDateEpochDay = current.endDateEpochDay,
                            isOneTime = current.isOneTime
                        )
                        repository.saveFeedingSchedule(schedule)
                    }.onSuccess { saved ->
                        if (current.editingId != null && saved.isActive) cancelReminder(saved.id)
                        val reminderScheduled = if (saved.isActive) scheduleReminder(saved) else { cancelReminder(saved.id); true }
                        _uiState.value = _uiState.value.copy(
                            time = "",
                            name = "Comida",
                            amountGrams = "",
                            portionLevel = null,
                            selectedWeekdays = setOf(FeedingCalendarPlanner.isoWeekday(current.selectedDateEpochDay)),
                            draftDateEpochDay = current.selectedDateEpochDay,
                            endDateEpochDay = null,
                            isOneTime = false,
                            draftIsActive = true,
                            editingId = null,
                            isFormOpen = false,
                            isSaving = false,
                            errorMessage = null,
                            noticeMessage = if (!reminderScheduled && saved.isActive)
                                "Rutina guardada. Activa las notificaciones para recibir el aviso educativo. Revisa la confirmación de horarios del ESP32 en Comidas."
                            else "Rutina guardada. Los avisos se aplican a las próximas fechas de esta programación. Revisa la confirmación de horarios del ESP32 en Comidas."
                        )
                    }.onFailure {
                if (it is CancellationException) throw it
                        _uiState.value = _uiState.value.copy(isSaving = false, errorMessage = "No se pudo guardar el horario.", noticeMessage = null)
                    }
                }
            }
        }
    }

    fun deleteSchedule(schedule: FeedingScheduleEntity) {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        _uiState.value = _uiState.value.copy(isSaving = true)
        viewModelScope.launch {
            runCatching { repository.deleteFeedingSchedule(schedule) }
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSaving = false)
                    cancelReminder(schedule.id)
                    if (_uiState.value.editingId == schedule.id) cancelEditing()
                    _uiState.value = _uiState.value.copy(noticeMessage = "Horario eliminado en la app. Revisa la confirmación del cambio en el ESP32.", errorMessage = null)
                }
                .onFailure { if (it is CancellationException) throw it; _uiState.value = _uiState.value.copy(isSaving = false, errorMessage = "No se pudo eliminar el horario.", noticeMessage = null) }
        }
    }

    fun setScheduleActive(schedule: FeedingScheduleEntity, active: Boolean) {
        if (_uiState.value.isSaving || _uiState.value.isPlanSaving) return
        _uiState.value = _uiState.value.copy(isSaving = true)
        viewModelScope.launch {
            runCatching { repository.setFeedingScheduleActive(schedule, active) }
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSaving = false)
                    val updated = schedule.copy(isActive = active)
                    val scheduled = if (active) scheduleReminder(updated) else { cancelReminder(schedule.id); true }
                    _uiState.value = _uiState.value.copy(
                        noticeMessage = when {
                            !active -> "Rutina pausada en la app. Revisa la confirmación del cambio en el ESP32."
                            !scheduled -> "Rutina activada, pero el aviso requiere permiso de notificaciones."
                            else -> "Rutina activada."
                        },
                        errorMessage = null
                    )
                }
                .onFailure { if (it is CancellationException) throw it; _uiState.value = _uiState.value.copy(isSaving = false, errorMessage = "No se pudo actualizar la rutina.", noticeMessage = null) }
        }
    }

    fun rescheduleReminders() {
        viewModelScope.launch {
            _uiState.value.schedules.filter { it.isActive }.forEach { schedule -> scheduleReminder(schedule) }
        }
    }

    fun notificationPermissionDenied() {
        _uiState.value = _uiState.value.copy(
            noticeMessage = "Android no concedió el permiso. Los horarios siguen guardados, pero los avisos educativos están desactivados.",
            errorMessage = null
        )
    }

    private fun scheduleReminder(schedule: FeedingScheduleEntity): Boolean = runCatching { reminderScheduler.schedule(schedule) }.getOrDefault(false)
    private fun cancelReminder(id: Long) { runCatching { reminderScheduler.cancel(id) } }

    private inline fun updateDraft(transform: FeedingUiState.() -> FeedingUiState) {
        if (!_uiState.value.isSaving && !_uiState.value.isPlanSaving) _uiState.value = _uiState.value.transform()
    }
}
