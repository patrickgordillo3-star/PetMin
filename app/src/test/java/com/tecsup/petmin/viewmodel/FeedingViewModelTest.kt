package com.tecsup.petmin.viewmodel

import com.tecsup.petmin.data.FeedingReminderScheduler
import com.tecsup.petmin.data.FeedingScheduleDao
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.PetMinRepository
import com.tecsup.petmin.data.PetProfileDao
import com.tecsup.petmin.data.PetProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FeedingViewModelTest {
    @Test fun migratedRoutineCannotBeActivatedUntilItsVisualPortionIsChosen() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = true)
        val pending = FeedingScheduleEntity(id = 7, timeMinutes = 720, isActive = false)
        dao.schedules.value = listOf(pending)
        val vm = viewModel()
        vm.setScheduleActive(pending, true)
        advanceUntilIdle()
        assertFalse(dao.schedules.value.single().isActive)
        assertTrue(vm.uiState.value.errorMessage!!.contains("porción visual"))
        vm.beginEditing(pending)
        vm.updatePortion(45)
        vm.saveSchedule()
        advanceUntilIdle()
        vm.setScheduleActive(dao.schedules.value.single(), true)
        advanceUntilIdle()
        assertTrue(dao.schedules.value.single().isActive)
        assertEquals(45, dao.schedules.value.single().portionLevel)
    }
    private lateinit var dao: ScheduleDao
    private lateinit var scheduler: FakeReminderScheduler

    @Before fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun savedScheduleStaysLocalWhenNotificationPermissionIsDenied() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = false)
        val viewModel = viewModel()
        viewModel.updateTime("15:30")
        viewModel.updatePortion(45)

        viewModel.saveSchedule()
        advanceUntilIdle()

        assertEquals(1, dao.schedules.value.size)
        assertTrue(viewModel.uiState.value.noticeMessage.orEmpty().contains("notificaciones"))
        assertTrue(scheduler.activeSchedules.isEmpty())
    }

    @Test fun savesTwoMealsAsOnePlanWithIndependentIdsAndDailyRecurrence() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()
        viewModel.beginMealPlan()
        viewModel.chooseMealCount(2)
        fillPlanMeal(viewModel, 0, "Primera comida", "08:00", "40")
        fillPlanMeal(viewModel, 1, "Segunda comida", "19:00", "50")
        viewModel.saveMealPlan()
        advanceUntilIdle()

        assertEquals(2, dao.schedules.value.size)
        assertEquals(2, dao.schedules.value.map { it.id }.distinct().size)
        assertEquals(setOf(480, 1140), dao.schedules.value.map { it.timeMinutes }.toSet())
        assertTrue(dao.schedules.value.all { it.daysOfWeekMask == com.tecsup.petmin.data.DayOfWeekMask.ALL_DAYS && it.startDateEpochDay == viewModel.uiState.value.selectedDateEpochDay })
        assertEquals(2, scheduler.activeSchedules.size)
        assertFalse(viewModel.uiState.value.isPlanOpen)
    }

    @Test fun savesThreeMealsInOnePlanOperation() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()
        viewModel.beginMealPlan()
        viewModel.chooseMealCount(3)
        fillPlanMeal(viewModel, 0, "Primera comida", "07:30", "35")
        fillPlanMeal(viewModel, 1, "Segunda comida", "13:00", "45")
        fillPlanMeal(viewModel, 2, "Tercera comida", "20:00", "40")
        viewModel.saveMealPlan()
        advanceUntilIdle()

        assertEquals(listOf("Primera comida", "Segunda comida", "Tercera comida"), dao.schedules.value.sortedBy { it.timeMinutes }.map { it.name })
        assertEquals(3, scheduler.activeSchedules.size)
    }

    @Test fun addsOneMealToAnExistingPlanWithoutChangingExistingRows() = runTest {
        val original = FeedingScheduleEntity(id = 3, timeMinutes = 8 * 60, portionLevel = 40, name = "Desayuno")
        dao = ScheduleDao().apply { schedules.value = listOf(original) }
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()
        viewModel.beginMealPlan()
        assertEquals(FeedingPlanMode.EXISTING, viewModel.uiState.value.planMode)
        viewModel.addMealToExistingPlan()
        val added = viewModel.uiState.value.planMeals.last()
        fillPlanMeal(viewModel, added.draftId, "Otra comida", "19:00", "30")
        viewModel.saveMealPlan()
        advanceUntilIdle()

        assertEquals(2, dao.schedules.value.size)
        val unchanged = dao.schedules.value.first { it.id == original.id }
        assertEquals(original.name, unchanged.name)
        assertEquals(original.timeMinutes, unchanged.timeMinutes)
        assertEquals(original.portionLevel, unchanged.portionLevel)
        assertTrue(dao.schedules.value.any { it.name == "Otra comida" })
    }

    @Test fun editingPlanChangesOnlyEditedMealAndDuplicateTimeShowsNonBlockingWarning() = runTest {
        val breakfast = FeedingScheduleEntity(id = 1, timeMinutes = 8 * 60, portionLevel = 40, name = "Desayuno")
        val dinner = FeedingScheduleEntity(id = 2, timeMinutes = 19 * 60, portionLevel = 50, name = "Cena")
        dao = ScheduleDao().apply { schedules.value = listOf(breakfast, dinner) }
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()
        viewModel.beginMealPlan()
        viewModel.editMealPlan()
        val breakfastDraft = viewModel.uiState.value.planMeals.first { it.scheduleId == breakfast.id }
        viewModel.updatePlanMeal(breakfastDraft.draftId) { copy(time = "19:00", portionLevel = 42) }
        viewModel.saveMealPlan()
        advanceUntilIdle()

        assertEquals(2, dao.schedules.value.size)
        assertEquals(42, dao.schedules.value.first { it.id == breakfast.id }.portionLevel)
        assertEquals(19 * 60, dao.schedules.value.first { it.id == breakfast.id }.timeMinutes)
        assertEquals(50, dao.schedules.value.first { it.id == dinner.id }.portionLevel)
        assertTrue(viewModel.uiState.value.planNoticeMessage.orEmpty().contains("puedes guardar"))
    }

    @Test fun sameTimeSchedulesKeepIndependentIdsAndReminders() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()
        add(viewModel, "Primera comida", "15:30", "40", (1..7).toSet())
        add(viewModel, "Segunda comida", "15:30", "30", (1..7).toSet())

        assertEquals(2, dao.schedules.value.size)
        assertEquals(2, dao.schedules.value.map { it.id }.distinct().size)
        assertEquals(setOf(dao.schedules.value[0].id, dao.schedules.value[1].id), scheduler.activeSchedules.keys)
        assertFalse(viewModel.uiState.value.isFormOpen)
        assertEquals(2, com.tecsup.petmin.data.FeedingCalendarPlanner.mealsForDate(
            dao.schedules.value,
            dao.schedules.value.first().startDateEpochDay!!
        ).size)

        val firstSchedule = dao.schedules.value.first()
        viewModel.setScheduleActive(firstSchedule, false)
        advanceUntilIdle()
        assertFalse(dao.schedules.value.first { it.id == firstSchedule.id }.isActive)
        viewModel.setScheduleActive(firstSchedule, true)
        advanceUntilIdle()
        assertTrue(dao.schedules.value.all { it.isActive })
        assertEquals(2, scheduler.activeSchedules.size)
    }

    @Test fun pausingRoutineCancelsItsScheduledReminder() = runTest {
        val schedule = FeedingScheduleEntity(id = 8, timeMinutes = 900, portionLevel = 50)
        dao = ScheduleDao().apply { schedules.value = listOf(schedule) }
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()

        viewModel.setScheduleActive(schedule, false)
        advanceUntilIdle()

        assertEquals(false, dao.schedules.value.single().isActive)
        assertEquals(listOf(8L), scheduler.cancelled)
    }

    @Test fun createsThreeMealsForOneDayAndDifferentWeeklyMeals() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()
        add(viewModel, "Desayuno", "08:00", "45", setOf(1))
        add(viewModel, "Almuerzo", "13:00", "55", setOf(1))
        add(viewModel, "Cena", "19:00", "40", setOf(1))
        assertEquals(listOf(480, 780, 1140), dao.schedules.value.sortedBy { it.timeMinutes }.map { it.timeMinutes })

        add(viewModel, "Comida de lunes", "07:00", "30", setOf(1))
        add(viewModel, "Comida de domingo", "07:00", "30", setOf(7))
        assertEquals(5, dao.schedules.value.size)
        assertEquals(setOf(1), dao.schedules.value.first { it.name == "Comida de lunes" }.let { com.tecsup.petmin.data.DayOfWeekMask.toDays(it.daysOfWeekMask) })
        assertEquals(setOf(7), dao.schedules.value.first { it.name == "Comida de domingo" }.let { com.tecsup.petmin.data.DayOfWeekMask.toDays(it.daysOfWeekMask) })
    }

    @Test fun twoWeeklyMealsCanRepeatEveryDayAtIndependentTimes() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()
        add(viewModel, "Rutina mañana", "08:00", "45", (1..7).toSet())
        add(viewModel, "Rutina tarde", "20:00", "35", (1..7).toSet())

        val selected = dao.schedules.value.first().startDateEpochDay!!
        assertEquals(2, com.tecsup.petmin.data.FeedingCalendarPlanner.mealsForDate(dao.schedules.value, selected).size)
        assertEquals(2, scheduler.activeSchedules.size)
        assertEquals(setOf(480, 1200), dao.schedules.value.map { it.timeMinutes }.toSet())
    }

    @Test fun oneTimeAndWeeklyMealCanOccurOnTheSameDayAndEachHasItsOwnAlarm() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()
        val day = com.tecsup.petmin.data.FeedingCalendarPlanner.today() + 3
        viewModel.selectCalendarDate(day)
        add(viewModel, "Rutina semanal", "12:00", "45", (1..7).toSet())
        viewModel.selectCalendarDate(day)
        viewModel.beginNewSchedule()
        viewModel.updateOneTime(true)
        viewModel.updateName("Comida única")
        viewModel.updateTime("18:00")
        viewModel.updatePortion(25)
        viewModel.saveSchedule()
        advanceUntilIdle()

        assertEquals(2, com.tecsup.petmin.data.FeedingCalendarPlanner.mealsForDate(dao.schedules.value, day).size)
        assertEquals(2, scheduler.activeSchedules.size)
        assertEquals(2, scheduler.activeSchedules.keys.distinct().size)
    }

    @Test fun editingOrDeletingOneMealDoesNotChangeTheOtherMeals() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()
        add(viewModel, "Desayuno", "08:00", "40", setOf(1))
        add(viewModel, "Almuerzo", "13:00", "50", setOf(1))
        val breakfast = dao.schedules.value.first { it.name == "Desayuno" }
        val lunch = dao.schedules.value.first { it.name == "Almuerzo" }

        viewModel.beginEditing(breakfast)
        viewModel.updatePortion(42)
        viewModel.saveSchedule()
        advanceUntilIdle()
        assertEquals(42, dao.schedules.value.first { it.id == breakfast.id }.portionLevel)
        assertEquals(lunch, dao.schedules.value.first { it.id == lunch.id })

        viewModel.deleteSchedule(breakfast)
        advanceUntilIdle()
        assertEquals(listOf(lunch), dao.schedules.value)
        assertTrue(scheduler.activeSchedules.containsKey(lunch.id))
    }

    @Test fun editingRoutineReplacesSameAlarmKeyInsteadOfCreatingAnother() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()
        add(viewModel, "Almuerzo", "12:00", "50", setOf(1, 2))
        val original = dao.schedules.value.single()
        viewModel.beginEditing(original)
        viewModel.updateTime("12:30")
        viewModel.saveSchedule()
        advanceUntilIdle()

        assertEquals(original.id, dao.schedules.value.single().id)
        assertEquals(1, scheduler.activeSchedules.size)
        assertEquals(750, scheduler.activeSchedules[original.id]?.timeMinutes)
    }

    @Test fun oneTimeMealUsesSelectedCalendarDateWithoutSelectingEveryWeekday() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()
        val selectedDate = com.tecsup.petmin.data.FeedingCalendarPlanner.today() + 2
        viewModel.selectCalendarDate(selectedDate)
        viewModel.beginNewSchedule()
        viewModel.updateOneTime(true)
        viewModel.updateName("Comida especial")
        viewModel.updateTime("12:00")
        viewModel.updatePortion(60)
        viewModel.saveSchedule()
        advanceUntilIdle()

        val saved = dao.schedules.value.single()
        assertTrue(saved.isOneTime)
        assertEquals(selectedDate, saved.startDateEpochDay)
        assertTrue(viewModel.uiState.value.selectedWeekdays.size == 1)
    }

    @Test fun deletingRoutineCancelsItsAlarm() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()
        add(viewModel, "Cena", "18:00", "45", setOf(5, 6, 7))
        val schedule = dao.schedules.value.single()
        viewModel.deleteSchedule(schedule)
        advanceUntilIdle()
        assertTrue(dao.schedules.value.isEmpty())
        assertEquals(listOf(schedule.id), scheduler.cancelled)
    }

    private suspend fun kotlinx.coroutines.test.TestScope.add(viewModel: FeedingViewModel, name: String, time: String, level: String, days: Set<Int>) {
        viewModel.beginNewSchedule()
        viewModel.updateName(name)
        viewModel.updateTime(time)
        viewModel.updatePortion(level.toInt())
        (viewModel.uiState.value.selectedWeekdays - days).forEach(viewModel::toggleWeekday)
        (days - viewModel.uiState.value.selectedWeekdays).forEach(viewModel::toggleWeekday)
        viewModel.saveSchedule()
        advanceUntilIdle()
    }

    private fun fillPlanMeal(viewModel: FeedingViewModel, index: Int, name: String, time: String, level: String) {
        val draft = viewModel.uiState.value.planMeals[index]
        fillPlanMeal(viewModel, draft.draftId, name, time, level)
    }

    private fun fillPlanMeal(viewModel: FeedingViewModel, draftId: Long, name: String, time: String, level: String) {
        viewModel.updatePlanMeal(draftId) { copy(name = name, time = time, portionLevel = level.toInt()) }
    }

    @Test fun visualPlanSavesTheChosenLevelWithoutCreatingAWeight() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = true)
        val vm = viewModel()
        vm.beginMealPlan()
        vm.customizeMealPlan()
        val draft = vm.uiState.value.planMeals.single()
        vm.updatePlanMeal(draft.draftId) { copy(time = "12:00", portionLevel = 63, notificationLeadMinutes = 45) }
        vm.saveMealPlan()
        advanceUntilIdle()
        val saved = dao.schedules.value.single()
        assertEquals(63, saved.portionLevel)
        assertEquals(45, saved.notificationLeadMinutes)
        vm.beginEditing(saved)
        assertEquals(63, vm.uiState.value.portionLevel)
        assertEquals(45, vm.uiState.value.notificationLeadMinutes)
        vm.updateChallengeAdvance(15)
        vm.updatePortion(28)
        vm.saveSchedule()
        advanceUntilIdle()
        assertEquals(28, dao.schedules.value.single().portionLevel)
        assertEquals(15, dao.schedules.value.single().notificationLeadMinutes)
    }

    @Test fun notificationResolutionChecksTheLatestStoredWindowAndIdentity() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = true)
        val vm = viewModel()
        val calendar = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.MINUTE, 45)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val at = calendar.timeInMillis
        val day = com.tecsup.petmin.data.FeedingCalendarPlanner.localDateEpochDay(at)
        val saved = FeedingScheduleEntity(id = 1, timeMinutes = calendar.get(java.util.Calendar.HOUR_OF_DAY) * 60 + calendar.get(java.util.Calendar.MINUTE),
            portionLevel = 50, notificationLeadMinutes = 60, isOneTime = true, startDateEpochDay = day)
        dao.schedules.value = listOf(saved)
        assertEquals(at, vm.challengeFor(1, at)!!.scheduledAtEpochMillis)
        assertEquals(null, vm.challengeFor(2, at))
        dao.schedules.value = listOf(saved.copy(notificationLeadMinutes = 15))
        assertEquals(null, vm.challengeFor(1, at))
        dao.schedules.value = listOf(saved.copy(isActive = false))
        assertEquals(null, vm.challengeFor(1, at))
    }

    @Test fun rapidSaveTapsCannotInsertDuplicateSchedulesOrPlans() = runTest {
        for (plan in listOf(false, true)) {
            dao = ScheduleDao()
            scheduler = FakeReminderScheduler(true)
            val vm = viewModel()
            if (plan) {
                vm.beginMealPlan(); vm.customizeMealPlan()
                vm.updatePlanMeal(vm.uiState.value.planMeals.single().draftId) { copy(time = "12:00", portionLevel = 50) }
            } else {
                vm.beginNewSchedule(); vm.updateTime("12:00"); vm.updatePortion(50)
            }
            val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
            dao.saveGate = gate
            if (plan) { vm.saveMealPlan(); vm.saveMealPlan() } else { vm.saveSchedule(); vm.saveSchedule() }
            assertEquals(1, dao.saveCalls)
            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(1, dao.schedules.value.size)
            assertFalse(vm.uiState.value.isSaving)
            assertFalse(vm.uiState.value.isPlanSaving)
        }
    }

    @Test fun notificationFailureDoesNotSkipOtherMealsOrUndoSavedData() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(false)
        val vm = viewModel()
        vm.beginMealPlan(); vm.chooseMealCount(3)
        vm.uiState.value.planMeals.forEachIndexed { index, draft -> vm.updatePlanMeal(draft.draftId) { copy(time = "${10 + index}:00", portionLevel = 50) } }
        vm.saveMealPlan()
        advanceUntilIdle()
        assertEquals(3, dao.schedules.value.size)
        assertEquals(3, scheduler.attempts)
        assertFalse(vm.uiState.value.isPlanSaving)
    }

    @Test fun failedScheduleLoadIsVisibleAndCanBeRetriedWithoutSavingAnEmptyReplacement() = runTest {
        dao = ScheduleDao().apply { failReads = true }
        scheduler = FakeReminderScheduler(true)
        val vm = viewModel()
        assertFalse(vm.uiState.value.isLoading)
        assertTrue(vm.uiState.value.loadErrorMessage != null)
        vm.updateTime("12:00"); vm.updatePortion(50); vm.saveSchedule()
        assertEquals(0, dao.saveCalls)
        dao.failReads = false
        vm.retryLoading()
        assertEquals(null, vm.uiState.value.loadErrorMessage)
    }

    @Test fun newWeeklyPlanBeginsOnTheSelectedFutureDate() = runTest {
        dao = ScheduleDao(); scheduler = FakeReminderScheduler(true)
        val vm = viewModel()
        val future = com.tecsup.petmin.data.FeedingCalendarPlanner.today() + 7
        vm.selectCalendarDate(future); vm.beginMealPlan(); vm.customizeMealPlan()
        vm.updatePlanMeal(vm.uiState.value.planMeals.single().draftId) { copy(time = "12:00", portionLevel = 50) }
        vm.saveMealPlan(); advanceUntilIdle()
        assertEquals(future, dao.schedules.value.single().startDateEpochDay)
    }

    private fun viewModel() = FeedingViewModel(PetMinRepository(ProfileDao(), dao), scheduler)

    private class FakeReminderScheduler(private val canSchedule: Boolean) : FeedingReminderScheduler {
        var attempts = 0
        val activeSchedules = mutableMapOf<Long, FeedingScheduleEntity>()
        val cancelled = mutableListOf<Long>()
        override fun schedule(schedule: FeedingScheduleEntity, nowEpochMillis: Long): Boolean {
            attempts++
            if (canSchedule) activeSchedules[schedule.id] = schedule
            return canSchedule
        }
        override fun cancel(scheduleId: Long) { cancelled += scheduleId; activeSchedules.remove(scheduleId) }
    }

    private class ProfileDao : PetProfileDao {
        private val profile = MutableStateFlow<PetProfileEntity?>(null)
        override fun observeProfile(profileId: Int): Flow<PetProfileEntity?> = profile
        override suspend fun upsert(profile: PetProfileEntity) { this.profile.value = profile }
        override suspend fun delete(profileId: Int) { profile.value = null }
    }

    private class ScheduleDao : FeedingScheduleDao {
        var failReads = false
        var saveGate: kotlinx.coroutines.CompletableDeferred<Unit>? = null
        var saveCalls = 0
        val schedules = MutableStateFlow<List<FeedingScheduleEntity>>(emptyList())
        override fun observeSchedules(): Flow<List<FeedingScheduleEntity>> = kotlinx.coroutines.flow.flow {
            if (failReads) error("simulated Room failure")
            emitAll(schedules)
        }
        override suspend fun getById(scheduleId: Long): FeedingScheduleEntity? = schedules.value.firstOrNull { it.id == scheduleId }
        override suspend fun getAllSchedules(): List<FeedingScheduleEntity> = schedules.value
        override suspend fun upsert(schedule: FeedingScheduleEntity): Long {
            saveCalls++
            saveGate?.await()
            val id = schedule.id.takeIf { it != 0L } ?: (schedules.value.maxOfOrNull { it.id } ?: 0L) + 1L
            schedules.value = schedules.value.filterNot { it.id == id } + schedule.copy(id = id)
            return id
        }
        override suspend fun deleteByIds(scheduleIds: List<Long>) { schedules.value = schedules.value.filterNot { it.id in scheduleIds } }
        override suspend fun delete(schedule: FeedingScheduleEntity) { schedules.value = schedules.value.filterNot { it.id == schedule.id } }
        override suspend fun setActive(scheduleId: Long, active: Boolean, updatedAt: Long) {
            schedules.value = schedules.value.map { if (it.id == scheduleId) it.copy(isActive = active, updatedAtEpochMillis = updatedAt) else it }
        }
    }
}
