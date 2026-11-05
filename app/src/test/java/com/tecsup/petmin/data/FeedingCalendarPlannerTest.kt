package com.tecsup.petmin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class FeedingCalendarPlannerTest {
    @Test fun monthGridStartsOnMondayAndIncludesSixWeeks() {
        val february2024 = FeedingCalendarPlanner.dateEpochDay(2024, Calendar.FEBRUARY, 1)
        val grid = FeedingCalendarPlanner.monthGrid(february2024)
        assertEquals(42, grid.size)
        assertEquals(FeedingCalendarPlanner.dateEpochDay(2024, Calendar.JANUARY, 29), grid.first().epochDay)
        assertEquals(FeedingCalendarPlanner.dateEpochDay(2024, Calendar.MARCH, 10), grid.last().epochDay)
        assertEquals(FeedingCalendarPlanner.startOfMonth(february2024), FeedingCalendarPlanner.addMonths(february2024, 0))
        assertEquals(FeedingCalendarPlanner.dateEpochDay(2024, Calendar.MARCH, 1), FeedingCalendarPlanner.addMonths(february2024, 1))
    }

    @Test fun weeklyScheduleAppearsOnlyOnSelectedDatesWithinItsRange() {
        val monday = FeedingCalendarPlanner.dateEpochDay(2026, Calendar.JUNE, 22)
        val sunday = FeedingCalendarPlanner.dateEpochDay(2026, Calendar.JUNE, 28)
        val wednesday = FeedingCalendarPlanner.dateEpochDay(2026, Calendar.JUNE, 24)
        val schedule = FeedingScheduleEntity(
            id = 9,
            timeMinutes = 12 * 60,
            amountGrams = 50,
            daysOfWeekMask = DayOfWeekMask.fromDays(setOf(1, 3, 5)),
            startDateEpochDay = monday,
            endDateEpochDay = sunday
        )
        assertTrue(FeedingCalendarPlanner.occursOn(schedule, monday))
        assertTrue(FeedingCalendarPlanner.occursOn(schedule, wednesday))
        assertFalse(FeedingCalendarPlanner.occursOn(schedule, sunday))
        assertFalse(FeedingCalendarPlanner.occursOn(schedule, monday - 1))
    }

    @Test fun oneTimeMealAppearsOnlyOnItsChosenDateAndAgendaIsChronological() {
        val day = FeedingCalendarPlanner.dateEpochDay(2026, Calendar.JUNE, 22)
        val next = day + 1
        val later = FeedingScheduleEntity(id = 1, timeMinutes = 19 * 60, amountGrams = 40, isOneTime = true, startDateEpochDay = day)
        val earlier = FeedingScheduleEntity(id = 2, timeMinutes = 8 * 60, amountGrams = 30, isOneTime = true, startDateEpochDay = day)
        val timezone = TimeZone.getTimeZone("America/Lima")
        val meals = FeedingCalendarPlanner.mealsForDate(listOf(later, earlier), day, timezone)
        assertEquals(listOf(2L, 1L), meals.map { it.schedule.id })
        assertFalse(FeedingCalendarPlanner.occursOn(later, next))
    }

    @Test fun agendaKeepsAllFiveMealsForTheSelectedDay() {
        val day = FeedingCalendarPlanner.dateEpochDay(2026, Calendar.JUNE, 22)
        val schedules = (1L..5L).map { id ->
            FeedingScheduleEntity(
                id = id,
                name = "Comida $id",
                timeMinutes = (6 + id * 2).toInt() * 60,
                amountGrams = 20,
                daysOfWeekMask = DayOfWeekMask.fromDays(setOf(1))
            )
        }

        val agenda = FeedingCalendarPlanner.mealsForDate(schedules, day, TimeZone.getTimeZone("America/Lima"))

        assertEquals(5, agenda.size)
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), agenda.map { it.schedule.id })
    }

    @Test fun dailySummaryCountsAllMealsButTotalsOnlyActiveScheduledGrams() {
        val meals = listOf(
            ScheduledMeal(FeedingScheduleEntity(id = 1, timeMinutes = 8 * 60, amountGrams = 40), 1L),
            ScheduledMeal(FeedingScheduleEntity(id = 2, timeMinutes = 13 * 60, amountGrams = 50, isActive = false), 2L),
            ScheduledMeal(FeedingScheduleEntity(id = 3, timeMinutes = 19 * 60, amountGrams = 35), 3L)
        )

        val summary = FeedingCalendarPlanner.dailySummary(meals)

        assertEquals(3, summary.mealCount)
        assertEquals(75, summary.activeScheduledGrams)
    }
}
