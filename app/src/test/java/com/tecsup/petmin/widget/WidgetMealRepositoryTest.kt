package com.tecsup.petmin.widget

import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.FeedingScheduleDao
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetMealRepositoryTest {
    private val zone = TimeZone.getTimeZone("America/Lima")
    private val now = Calendar.getInstance(zone).apply {
        clear(); set(2026, Calendar.NOVEMBER, 24, 12, 0)
    }.timeInMillis
    private val day = com.tecsup.petmin.data.FeedingCalendarPlanner.localDateEpochDay(now, zone)
    private val meal = FeedingScheduleEntity(id = 1, timeMinutes = 13 * 60,
        amountGrams = null, portionLevel = 63, name = "Prueba de widget")

    @Test fun chronologicalSelectionComparesActualDatesRatherThanClockTimes() {
        val tomorrow = meal.copy(id = 2, timeMinutes = 8 * 60, startDateEpochDay = day + 1)
        val selected = WidgetMealRepository.nextMeal(listOf(tomorrow, meal), now, zone)!!
        assertEquals(1L, selected.schedule.id)
        assertEquals(63, selected.schedule.portionLevel)
        assertNull(selected.schedule.amountGrams)
    }

    @Test fun pausedAndExpiredSingleMealsDoNotHideTheNextActiveMeal() {
        val expired = meal.copy(id = 2, timeMinutes = 9 * 60, isOneTime = true, startDateEpochDay = day)
        val paused = meal.copy(id = 3, timeMinutes = 12 * 60 + 1, isActive = false)
        assertEquals(meal, WidgetMealRepository.nextMeal(listOf(expired, paused, meal), now, zone)!!.schedule)
    }

    @Test fun noSchedulesOrOnlyExpiredMealsProduceAnHonestEmptyState() {
        assertNull(WidgetMealRepository.nextMeal(emptyList(), now, zone))
        val ended = meal.copy(endDateEpochDay = day - 1)
        assertNull(WidgetMealRepository.nextMeal(listOf(ended), now, zone))
    }

    @Test fun theNextOccurrenceChangesWhenTheDisplayedMealTimePasses() {
        val at = WidgetMealRepository.nextMeal(listOf(meal), now, zone)!!.scheduledAtEpochMillis
        val next = WidgetMealRepository.nextMeal(listOf(meal), at, zone)!!
        assertTrue(next.scheduledAtEpochMillis > at)
        assertEquals(at + 86_400_000, next.scheduledAtEpochMillis)
    }

    @Test fun storageFailureIsAnErrorRatherThanAnEmptySchedule() = runTest {
        val repository = WidgetMealRepository(ReadOnlyDao(flow { error("Storage unavailable") }))
        assertEquals(WidgetMealState.Error, repository.observe().first())
    }

    @Test fun roomChangesUpdateTheActiveWidgetWithoutAnActivity() = runTest {
        val rows = MutableStateFlow(emptyList<FeedingScheduleEntity>())
        val repository = WidgetMealRepository(ReadOnlyDao(rows))
        val states = async { repository.observe().take(2).toList() }
        runCurrent()
        rows.value = listOf(meal)
        runCurrent()
        val values = states.await()
        assertEquals(WidgetMealState.Ready(null), values.first())
        assertEquals(meal, (values.last() as WidgetMealState.Ready).meal!!.schedule)
    }

    private class ReadOnlyDao(private val rows: Flow<List<FeedingScheduleEntity>>) : FeedingScheduleDao {
        override fun observeSchedules() = rows
        override suspend fun getById(scheduleId: Long): FeedingScheduleEntity? = error("Not used")
        override suspend fun getAllSchedules(): List<FeedingScheduleEntity> = error("Not used")
        override suspend fun upsert(schedule: FeedingScheduleEntity): Long = error("Widget must not write")
        override suspend fun deleteByIds(scheduleIds: List<Long>) = error("Widget must not write")
        override suspend fun delete(schedule: FeedingScheduleEntity) = error("Widget must not write")
        override suspend fun setActive(scheduleId: Long, active: Boolean, updatedAt: Long) = error("Widget must not write")
    }
}
