package com.tecsup.petmin.data

import java.util.Calendar
import java.util.TimeZone

data class PlannedFeedingReminder(val scheduledAtEpochMillis: Long, val reminderAtEpochMillis: Long)

/** Calculates the next local-calendar meal and its educational reminder without promising exact delivery. */
object FeedingReminderPlanner {
    fun next(schedule: FeedingScheduleEntity, nowEpochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): PlannedFeedingReminder {
        require(schedule.timeMinutes in 0..1439)
        require(schedule.notificationLeadMinutes in 0..1440)
        require(schedule.daysOfWeekMask in 1..DayOfWeekMask.ALL_DAYS)
        val todayEpochDay = FeedingCalendarPlanner.localDateEpochDay(nowEpochMillis, timeZone)
        val firstDate = if (schedule.isOneTime) schedule.startDateEpochDay ?: todayEpochDay
        else maxOf(todayEpochDay, schedule.startDateEpochDay ?: todayEpochDay)
        if (schedule.isOneTime && firstDate < todayEpochDay) error("La comida única ya pasó.")
        val daysToCheck = if (schedule.isOneTime) 0..0 else 0..7
        for (dayOffset in daysToCheck) {
            val date = firstDate + dayOffset
            if (!FeedingCalendarPlanner.occursOn(schedule, date)) continue
            val parts = FeedingCalendarPlanner.dateParts(date)
            val meal = Calendar.getInstance(timeZone).apply {
                clear()
                set(parts.year, parts.month, parts.day, schedule.timeMinutes / 60, schedule.timeMinutes % 60, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (meal.timeInMillis <= nowEpochMillis) continue
            val reminderAt = meal.timeInMillis - schedule.notificationLeadMinutes * 60_000L
            return PlannedFeedingReminder(meal.timeInMillis, reminderAt)
        }
        error("No se encontró una próxima comida dentro de los próximos ocho días.")
    }

    /** Keeps the upcoming meal visible even if its early reminder has already been delivered. */
    fun nextToNotify(
        schedule: FeedingScheduleEntity,
        nowEpochMillis: Long,
        lastNotifiedAt: Long?,
        timeZone: TimeZone = TimeZone.getDefault()
    ): PlannedFeedingReminder {
        var planned = next(schedule, nowEpochMillis, timeZone)
        if (planned.scheduledAtEpochMillis == lastNotifiedAt) {
            planned = next(schedule, planned.scheduledAtEpochMillis, timeZone)
        }
        // A newly saved routine less than 30 minutes away gets one immediate notice.
        return planned.copy(reminderAtEpochMillis = maxOf(planned.reminderAtEpochMillis, nowEpochMillis))
    }

    /** Accepts early notices across midnight and rejects stale alarms after a routine is edited. */
    fun canDeliver(
        schedule: FeedingScheduleEntity,
        scheduledAt: Long,
        now: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        if (!schedule.isActive) return false
        val meal = Calendar.getInstance(timeZone).apply { timeInMillis = scheduledAt }
        if (meal.get(Calendar.HOUR_OF_DAY) * 60 + meal.get(Calendar.MINUTE) != schedule.timeMinutes) return false
        val mealDate = FeedingCalendarPlanner.localDateEpochDay(scheduledAt, timeZone)
        if (!FeedingCalendarPlanner.occursOn(schedule, mealDate)) return false
        return now >= scheduledAt - schedule.notificationLeadMinutes * 60_000L &&
            (now < scheduledAt || FeedingCalendarPlanner.localDateEpochDay(now, timeZone) == mealDate)
    }

    fun isoWeekday(calendarDay: Int): Int = when (calendarDay) {
        Calendar.SUNDAY -> 7
        else -> calendarDay - 1
    }
}
