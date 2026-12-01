package com.tecsup.petmin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class FeedingReminderPlannerTest {
    private val zone = TimeZone.getTimeZone("America/Lima")

    @Test fun mealAt1530ProducesReminderAt1500WithoutMovingTheChallenge() {
        val now = calendar(2026, Calendar.JUNE, 18, 12, 0).timeInMillis
        val result = FeedingReminderPlanner.next(FeedingScheduleEntity(id = 3, timeMinutes = 15 * 60 + 30, amountGrams = 40), now, zone)
        assertEquals(calendar(2026, Calendar.JUNE, 18, 15, 0).timeInMillis, result.reminderAtEpochMillis)
        assertEquals(calendar(2026, Calendar.JUNE, 18, 15, 30).timeInMillis, result.scheduledAtEpochMillis)
    }

    @Test fun afterMidnightMealReminderArrivesOnThePreviousDate() {
        val now = calendar(2026, Calendar.JUNE, 18, 23, 30).timeInMillis
        val result = FeedingReminderPlanner.next(FeedingScheduleEntity(id = 4, timeMinutes = 15, amountGrams = 30), now, zone)
        assertEquals(calendar(2026, Calendar.JUNE, 18, 23, 45).timeInMillis, result.reminderAtEpochMillis)
        assertEquals(calendar(2026, Calendar.JUNE, 19, 0, 15).timeInMillis, result.scheduledAtEpochMillis)
    }

    @Test fun mondayOnlyRoutineSkipsSundayAndUsesMondayReminder() {
        val now = calendar(2026, Calendar.JUNE, 21, 22, 0).timeInMillis // Sunday
        val monday = FeedingScheduleEntity(
            id = 7,
            timeMinutes = 7 * 60,
            amountGrams = 40,
            daysOfWeekMask = DayOfWeekMask.fromDays(setOf(1))
        )
        val result = FeedingReminderPlanner.next(monday, now, zone)
        assertEquals(calendar(2026, Calendar.JUNE, 22, 7, 0).timeInMillis, result.scheduledAtEpochMillis)
        assertEquals(calendar(2026, Calendar.JUNE, 22, 6, 30).timeInMillis, result.reminderAtEpochMillis)
    }

    @Test fun sundayOnlyRoutineCanHaveASeparateSundayOccurrence() {
        val now = calendar(2026, Calendar.JUNE, 16, 10, 0).timeInMillis // Tuesday
        val sunday = FeedingScheduleEntity(
            id = 8,
            timeMinutes = 9 * 60,
            amountGrams = 35,
            daysOfWeekMask = DayOfWeekMask.fromDays(setOf(7))
        )
        val result = FeedingReminderPlanner.next(sunday, now, zone)
        assertEquals(calendar(2026, Calendar.JUNE, 21, 9, 0).timeInMillis, result.scheduledAtEpochMillis)
    }

    @Test fun oneTimeMealSchedulesReminderForItsSelectedFutureDateOnly() {
        val now = calendar(2026, Calendar.JUNE, 18, 10, 0).timeInMillis
        val selectedDay = FeedingCalendarPlanner.dateEpochDay(2026, Calendar.JUNE, 25)
        val single = FeedingScheduleEntity(
            id = 22,
            timeMinutes = 8 * 60,
            amountGrams = 35,
            isOneTime = true,
            startDateEpochDay = selectedDay
        )
        val planned = FeedingReminderPlanner.next(single, now, zone)
        assertEquals(calendar(2026, Calendar.JUNE, 25, 8, 0).timeInMillis, planned.scheduledAtEpochMillis)
        assertEquals(calendar(2026, Calendar.JUNE, 25, 7, 30).timeInMillis, planned.reminderAtEpochMillis)
    }

    @Test fun aNewChallengeLessThanThirtyMinutesAwayGetsOneImmediateNotice() {
        val now = calendar(2026, Calendar.JUNE, 18, 15, 10).timeInMillis
        val schedule = FeedingScheduleEntity(id = 1, timeMinutes = 15 * 60 + 30, amountGrams = 40)
        val planned = FeedingReminderPlanner.nextToNotify(schedule, now, null, zone)
        assertEquals(now, planned.reminderAtEpochMillis)
        assertEquals(calendar(2026, Calendar.JUNE, 18, 15, 30).timeInMillis, planned.scheduledAtEpochMillis)
    }

    @Test fun deliveredReminderIsNotRepeatedButHomeStillShowsTheUpcomingMeal() {
        val now = calendar(2026, Calendar.JUNE, 18, 15, 5).timeInMillis
        val mealAt = calendar(2026, Calendar.JUNE, 18, 15, 30).timeInMillis
        val schedule = FeedingScheduleEntity(id = 1, timeMinutes = 15 * 60 + 30, amountGrams = 40)
        val nextNotice = FeedingReminderPlanner.nextToNotify(schedule, now, mealAt, zone)
        assertEquals(calendar(2026, Calendar.JUNE, 19, 15, 0).timeInMillis, nextNotice.reminderAtEpochMillis)
        assertEquals(mealAt, FeedingReminderPlanner.next(schedule, now, zone).scheduledAtEpochMillis)
    }

    @Test fun deliveredOneTimeMealDoesNotScheduleAnotherNotice() {
        val now = calendar(2026, Calendar.JUNE, 18, 15, 5).timeInMillis
        val mealAt = calendar(2026, Calendar.JUNE, 18, 15, 30).timeInMillis
        val schedule = FeedingScheduleEntity(timeMinutes = 15 * 60 + 30, amountGrams = 40,
            isOneTime = true, startDateEpochDay = FeedingCalendarPlanner.dateEpochDay(2026, Calendar.JUNE, 18))
        assertThrows(IllegalStateException::class.java) {
            FeedingReminderPlanner.nextToNotify(schedule, now, mealAt, zone)
        }
    }

    @Test fun notificationIsAcceptedThirtyMinutesBeforeAndAcrossMidnight() {
        val mealAt = calendar(2026, Calendar.JUNE, 19, 0, 15).timeInMillis
        val schedule = FeedingScheduleEntity(timeMinutes = 15, amountGrams = 40, isOneTime = true,
            startDateEpochDay = FeedingCalendarPlanner.dateEpochDay(2026, Calendar.JUNE, 19))
        assertTrue(FeedingReminderPlanner.canDeliver(schedule, mealAt, mealAt - 30 * 60_000, zone))
        assertFalse(FeedingReminderPlanner.canDeliver(schedule, mealAt, mealAt - 31 * 60_000, zone))
        assertTrue(FeedingReminderPlanner.canDeliver(schedule, mealAt, mealAt + 5 * 60_000, zone))
        assertFalse(FeedingReminderPlanner.canDeliver(schedule, mealAt,
            calendar(2026, Calendar.JUNE, 20, 0, 0).timeInMillis, zone))
    }

    @Test fun staleAlarmCannotNotifyAPausedEditedOrRescheduledChallenge() {
        val mealAt = calendar(2026, Calendar.JUNE, 18, 15, 30).timeInMillis
        val now = mealAt - 30 * 60_000
        val schedule = FeedingScheduleEntity(timeMinutes = 15 * 60 + 30, amountGrams = 40)
        assertFalse(FeedingReminderPlanner.canDeliver(schedule.copy(isActive = false), mealAt, now, zone))
        assertFalse(FeedingReminderPlanner.canDeliver(schedule.copy(timeMinutes = 16 * 60), mealAt, now, zone))
        assertFalse(FeedingReminderPlanner.canDeliver(schedule.copy(isOneTime = true,
            startDateEpochDay = FeedingCalendarPlanner.dateEpochDay(2026, Calendar.JUNE, 19)), mealAt, now, zone))
    }

    @Test fun eachRoutineDateGetsItsOwnOccurrenceId() {
        val monday = FeedingOccurrenceEntity.idFor(12L, calendar(2026, Calendar.JUNE, 22, 12, 0).timeInMillis)
        val tuesday = FeedingOccurrenceEntity.idFor(12L, calendar(2026, Calendar.JUNE, 23, 12, 0).timeInMillis)
        assertNotEquals(monday, tuesday)
    }

    @Test fun duplicateAlarmForSameLocalDateUsesSameOccurrenceId() {
        val scheduledAt = calendar(2026, Calendar.JUNE, 22, 12, 0).timeInMillis
        val duplicateDelivery = scheduledAt + 60_000
        assertEquals(
            FeedingOccurrenceEntity.idFor(12L, scheduledAt, zone),
            FeedingOccurrenceEntity.idFor(12L, duplicateDelivery, zone)
        )
    }

    @Test fun adultLeadTimeControlsBothTheEarlyNoticeAndItsOpeningWindow() {
        val mealAt = calendar(2026, Calendar.JUNE, 19, 0, 15).timeInMillis
        val now = calendar(2026, Calendar.JUNE, 18, 20, 0).timeInMillis
        for (lead in listOf(0, 15, 30, 60, 120)) {
            val schedule = FeedingScheduleEntity(timeMinutes = 15, amountGrams = null, portionLevel = 50,
                notificationLeadMinutes = lead, isOneTime = true,
                startDateEpochDay = FeedingCalendarPlanner.dateEpochDay(2026, Calendar.JUNE, 19))
            assertEquals(mealAt - lead * 60_000L, FeedingReminderPlanner.next(schedule, now, zone).reminderAtEpochMillis)
            assertFalse(FeedingReminderPlanner.canDeliver(schedule, mealAt, mealAt - lead * 60_000L - 1, zone))
            assertTrue(FeedingReminderPlanner.canDeliver(schedule, mealAt, mealAt - lead * 60_000L, zone))
        }
    }

    private fun calendar(year: Int, month: Int, day: Int, hour: Int, minute: Int): Calendar = Calendar.getInstance(zone).apply {
        set(year, month, day, hour, minute, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun assertNotEquals(expected: Any, actual: Any) = org.junit.Assert.assertNotEquals(expected, actual)
}
