package com.tecsup.petmin.viewmodel

import com.tecsup.petmin.data.FeedingReminderScheduler
import com.tecsup.petmin.data.FeedingScheduleDao
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.PetMinRepository
import com.tecsup.petmin.data.PetProfileDao
import com.tecsup.petmin.data.PetProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FeedingViewModelTest {
    private lateinit var dao: ScheduleDao
    private lateinit var scheduler: FakeReminderScheduler

    @Before fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun savedScheduleStaysLocalWhenNotificationPermissionIsDenied() = runTest {
        dao = ScheduleDao()
        scheduler = FakeReminderScheduler(canSchedule = false)
        val viewModel = viewModel()
        viewModel.updateTime("15:30")
        viewModel.updateAmount("45")

        viewModel.saveSchedule()
        advanceUntilIdle()

        assertEquals(1, dao.schedules.value.size)
        assertTrue(viewModel.uiState.value.noticeMessage.orEmpty().contains("notificaciones"))
        assertTrue(scheduler.activeSchedules.isEmpty())
    }

    @Test fun duplicateSchedulesAreRejectedBeforeSaving() = runTest {
        dao = ScheduleDao().apply { schedules.value = listOf(FeedingScheduleEntity(id = 4, timeMinutes = 930, amountGrams = 40)) }
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()
        viewModel.updateTime("15:30")
        viewModel.updateAmount("30")
        viewModel.saveSchedule()

        assertTrue(viewModel.uiState.value.errorMessage.orEmpty().contains("comida activa"))
        assertEquals(1, dao.schedules.value.size)
    }

    @Test fun pausingRoutineCancelsItsScheduledReminder() = runTest {
        val schedule = FeedingScheduleEntity(id = 8, timeMinutes = 900, amountGrams = 50)
        dao = ScheduleDao().apply { schedules.value = listOf(schedule) }
        scheduler = FakeReminderScheduler(canSchedule = true)
        val viewModel = viewModel()

        viewModel.setScheduleActive(schedule, false)
        advanceUntilIdle()

        assertEquals(false, dao.schedules.value.single().isActive)
        assertEquals(listOf(8L), scheduler.cancelled)
    }

    @Test fun createsThreeMealsForOneDayAndAllowsDifferentMealsOnMondayAndSunday() = runTest {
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

    private suspend fun kotlinx.coroutines.test.TestScope.add(viewModel: FeedingViewModel, name: String, time: String, grams: String, days: Set<Int>) {
        viewModel.updateName(name)
        viewModel.updateTime(time)
        viewModel.updateAmount(grams)
        (1..7).filterNot { it in days }.forEach(viewModel::toggleWeekday)
        viewModel.saveSchedule()
        advanceUntilIdle()
    }

    private fun viewModel() = FeedingViewModel(PetMinRepository(ProfileDao(), dao), scheduler)

    private class FakeReminderScheduler(private val canSchedule: Boolean) : FeedingReminderScheduler {
        val activeSchedules = mutableMapOf<Long, FeedingScheduleEntity>()
        val cancelled = mutableListOf<Long>()
        override fun schedule(schedule: FeedingScheduleEntity, nowEpochMillis: Long): Boolean {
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
        val schedules = MutableStateFlow<List<FeedingScheduleEntity>>(emptyList())
        override fun observeSchedules(): Flow<List<FeedingScheduleEntity>> = schedules
        override suspend fun getById(scheduleId: Long): FeedingScheduleEntity? = schedules.value.firstOrNull { it.id == scheduleId }
        override suspend fun upsert(schedule: FeedingScheduleEntity): Long {
            val id = schedule.id.takeIf { it != 0L } ?: (schedules.value.maxOfOrNull { it.id } ?: 0L) + 1L
            schedules.value = schedules.value.filterNot { it.id == id } + schedule.copy(id = id)
            return id
        }
        override suspend fun delete(schedule: FeedingScheduleEntity) { schedules.value = schedules.value.filterNot { it.id == schedule.id } }
        override suspend fun setActive(scheduleId: Long, active: Boolean, updatedAt: Long) {
            schedules.value = schedules.value.map { if (it.id == scheduleId) it.copy(isActive = active, updatedAtEpochMillis = updatedAt) else it }
        }
    }
}
