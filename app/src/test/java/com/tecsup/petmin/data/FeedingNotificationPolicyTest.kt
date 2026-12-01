package com.tecsup.petmin.data

import org.junit.Assert.*
import org.junit.Test

class FeedingNotificationPolicyTest {
    @Test fun completedChallengesNeverProduceAnotherReminder() {
        assertFalse(FeedingNotificationPolicy.shouldNotify(1_000_000L, 900_000L, true))
    }
    @Test fun delayedReminderExpiresWithTheExistingServoGraceWindow() {
        val mealAt = 1_000_000L
        assertTrue(FeedingNotificationPolicy.shouldNotify(mealAt, mealAt - 30 * 60_000L, false))
        assertTrue(FeedingNotificationPolicy.shouldNotify(mealAt, mealAt + 30_000, false))
        assertFalse(FeedingNotificationPolicy.shouldNotify(mealAt, mealAt + 30_001, false))
    }
    @Test fun notificationsAreIsolatedByAccountAndRoutine() {
        assertNotEquals(FeedingNotificationPolicy.tag("first-account", 1), FeedingNotificationPolicy.tag("second-account", 1))
        assertNotEquals(FeedingNotificationPolicy.tag("first-account", 1), FeedingNotificationPolicy.tag("first-account", 2))
    }
}
