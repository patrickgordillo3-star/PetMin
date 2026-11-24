package com.tecsup.petmin.data

import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class ChallengeWindowTest {
    private val day = FeedingCalendarPlanner.today()
    private fun at(hour: Int, minute: Int = 0): Long {
        val parts = FeedingCalendarPlanner.dateParts(day)
        return Calendar.getInstance().apply { clear(); set(parts.year, parts.month, parts.day, hour, minute, 0) }.timeInMillis
    }

    @Test fun defaultWindowStartsThirtyMinutesBeforeAndNeverMovesTheMealTime() {
        val meal = FeedingScheduleEntity(id = 1, timeMinutes = 12 * 60, amountGrams = null, portionLevel = 50)
        assertTrue(MealMissionPolicy.challengeMeals(listOf(meal), at(11, 29)).isEmpty())
        val available = MealMissionPolicy.challengeMeals(listOf(meal), at(11, 30)).single()
        assertEquals(at(12), available.scheduledAtEpochMillis)
    }

    @Test fun configurableWindowAlsoWorksAcrossMidnight() {
        val meal = FeedingScheduleEntity(id = 1, timeMinutes = 15, amountGrams = null, portionLevel = 50,
            startDateEpochDay = day + 1, isOneTime = true, notificationLeadMinutes = 60)
        assertTrue(MealMissionPolicy.challengeMeals(listOf(meal), at(23, 14)).isEmpty())
        assertEquals(1, MealMissionPolicy.challengeMeals(listOf(meal), at(23, 15)).size)
        assertTrue(MealMissionPolicy.challengeMeals(listOf(meal.copy(isActive = false)), at(23, 30)).isEmpty())
    }

    @Test fun zeroAdvanceKeepsTheChallengeClosedUntilTheMealTime() {
        val meal = FeedingScheduleEntity(id = 1, timeMinutes = 12 * 60, amountGrams = null, portionLevel = 50, notificationLeadMinutes = 0)
        assertTrue(MealMissionPolicy.challengeMeals(listOf(meal), at(11, 59)).isEmpty())
        assertEquals(1, MealMissionPolicy.challengeMeals(listOf(meal), at(12)).size)
    }
}
