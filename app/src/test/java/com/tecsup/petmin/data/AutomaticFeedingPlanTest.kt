package com.tecsup.petmin.data

import com.tecsup.petmin.data.esp32.AutomaticFeedingPlan
import org.junit.Assert.*
import org.junit.Test
import java.util.TimeZone

class AutomaticFeedingPlanTest {
    private val zone = TimeZone.getTimeZone("America/Lima")
    private val meal = FeedingScheduleEntity(id = 1, timeMinutes = 12 * 60, amountGrams = null, portionLevel = 50)

    @Test fun timingUsesTheMealTimeAndPortionNotTheChallengeAdvance() {
        val plan = AutomaticFeedingPlan.from(listOf(meal), 3000, zone)
        assertEquals(-18000, plan.offsetSeconds)
        assertEquals(720, plan.rules.single().minute)
        assertEquals(1500, plan.rules.single().durationMs)
        assertNotEquals(plan.version, AutomaticFeedingPlan.from(listOf(meal.copy(notificationLeadMinutes = 90)), 3000, zone).version)
        assertEquals(90, AutomaticFeedingPlan.from(listOf(meal.copy(notificationLeadMinutes = 90)), 3000, zone).rules.single().leadMinutes)
        assertNotEquals(plan.version, AutomaticFeedingPlan.from(listOf(meal.copy(portionLevel = 75)), 3000, zone).version)
    }

    @Test fun pausedAndDeletedRoutinesProduceAnEmptyReplacementPlan() {
        assertTrue(AutomaticFeedingPlan.from(listOf(meal.copy(isActive = false)), 3000, zone).rules.isEmpty())
        assertTrue(AutomaticFeedingPlan.from(emptyList(), 3000, zone).rules.isEmpty())
    }

    @Test fun overlappingRulesAndLegacyWeightsAreNotArmed() {
        assertThrows(IllegalArgumentException::class.java) {
            AutomaticFeedingPlan.from(listOf(meal, meal.copy(id = 2)), 3000, zone)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AutomaticFeedingPlan.from(listOf(meal.copy(portionLevel = null, amountGrams = 40)), 3000, zone)
        }
    }

    @Test fun distinctWeekdaysCanShareTimeAndOneTimeMealsKeepTheirExactDate() {
        val first = meal.copy(daysOfWeekMask = 1)
        val second = meal.copy(id = 2, daysOfWeekMask = 2)
        assertEquals(2, AutomaticFeedingPlan.from(listOf(second, first), 3000, zone).rules.size)
        assertEquals(AutomaticFeedingPlan.from(listOf(first, second), 3000, zone).version,
            AutomaticFeedingPlan.from(listOf(second, first), 3000, zone).version)
        val one = AutomaticFeedingPlan.from(listOf(meal.copy(isOneTime = true, startDateEpochDay = 21000)), 3000, zone).rules.single()
        assertEquals(21000L, one.firstDay)
        assertEquals(one.firstDay, one.lastDay)
        assertEquals(1 shl ((21000L + 3) % 7).toInt(), one.days)
    }

    @Test fun clearingTheDevicePlanRemainsPossibleAfterMovingToASeasonalTimeZone() {
        assertTrue(AutomaticFeedingPlan.from(emptyList(), 3000, TimeZone.getTimeZone("America/New_York")).rules.isEmpty())
    }

    @Test fun excessiveCapacityAndSeasonalTimeZonesAreExplicitlyRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            AutomaticFeedingPlan.from((1L..17L).map { meal.copy(id = it, timeMinutes = it.toInt()) }, 3000, zone)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AutomaticFeedingPlan.from(listOf(meal), 3000, TimeZone.getTimeZone("America/New_York"))
        }
    }
}
