package com.tecsup.petmin.data

import org.junit.Assert.*
import org.junit.Test

class VisualPortionTest {
    @Test fun relativeLevelsChangeDurationWithinTheConfirmedDeviceLimit() {
        assertEquals(750, VisualPortion.durationMillis(25, 3_000))
        assertEquals(1_500, VisualPortion.durationMillis(50, 3_000))
        assertEquals(3_000, VisualPortion.durationMillis(100, 3_000))
        assertEquals(500, VisualPortion.durationMillis(50, 1_000))
        assertEquals(1, VisualPortion.durationMillis(1, 1))
    }

    @Test fun invalidOrUnconfirmedLimitsNeverProduceACommandDuration() {
        listOf(0, 101).forEach { level -> assertThrows(IllegalArgumentException::class.java) { VisualPortion.durationMillis(level, 3_000) } }
        listOf(0, -1, 3_001, Int.MAX_VALUE).forEach { limit -> assertThrows(IllegalArgumentException::class.java) { VisualPortion.durationMillis(50, limit) } }
    }

    @Test fun visualSelectionDoesNotInventGramsAndKeepsLegacyRecordsReadable() {
        val result = FeedingScheduleValidator.validate("Comida", "12:00", "", DayOfWeekMask.ALL_DAYS, 50)
        assertTrue(result is FeedingScheduleValidation.Valid)
        result as FeedingScheduleValidation.Valid
        assertNull(result.amountGrams)
        assertEquals(50, result.portionLevel)
        assertEquals("Porción media · ajuste 50", VisualPortion.description(null, 50))
        assertEquals("40 g · registro anterior", VisualPortion.description(40, null))
    }

    @Test fun invalidVisualLevelsAreRejectedInsteadOfUsingLegacyWeights() {
        listOf(0, 101).forEach { level ->
            assertTrue(FeedingScheduleValidator.validate("Comida", "12:00", "40", DayOfWeekMask.ALL_DAYS, level) is FeedingScheduleValidation.Invalid)
        }
    }

    @Test fun aChangedPortionInvalidatesTheCompletedMissionSnapshot() {
        val calendar = java.util.Calendar.getInstance().apply { set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }
        val now = calendar.timeInMillis
        val minute = calendar.get(java.util.Calendar.HOUR_OF_DAY) * 60 + calendar.get(java.util.Calendar.MINUTE)
        val schedule = FeedingScheduleEntity(id = 1, timeMinutes = minute, amountGrams = null, portionLevel = 50)
        val meal = MealMissionPolicy.dueMeals(listOf(schedule), now).single()
        val mission = FeedingOccurrenceEntity("test", 1, meal.scheduledAtEpochMillis, null,
            missionStatus = "COMPLETED", correctAnswers = 5, portionLevel = 50)
        assertTrue(MealMissionPolicy.isEligible(mission, listOf(schedule), now))
        assertFalse(MealMissionPolicy.isEligible(mission, listOf(schedule.copy(portionLevel = 75)), now))
    }
}
