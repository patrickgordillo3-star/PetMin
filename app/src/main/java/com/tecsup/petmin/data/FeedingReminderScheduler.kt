package com.tecsup.petmin.data

interface FeedingReminderScheduler {
    /** Returns false when Android notification permission is currently unavailable. */
    fun schedule(schedule: FeedingScheduleEntity, nowEpochMillis: Long = System.currentTimeMillis()): Boolean
    fun cancel(scheduleId: Long)
    fun dismissOccurrence(scheduleId: Long, scheduledAt: Long) = Unit
}

object NoOpFeedingReminderScheduler : FeedingReminderScheduler {
    override fun schedule(schedule: FeedingScheduleEntity, nowEpochMillis: Long) = false
    override fun cancel(scheduleId: Long) = Unit
}
