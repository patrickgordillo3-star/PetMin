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
        val today = Calendar.getInstance(timeZone).apply { timeInMillis = nowEpochMillis }
        repeat(8) { dayOffset ->
            val meal = (today.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.HOUR_OF_DAY, schedule.timeMinutes / 60)
                set(Calendar.MINUTE, schedule.timeMinutes % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val isoDay = isoWeekday(meal.get(Calendar.DAY_OF_WEEK))
            if (!DayOfWeekMask.contains(schedule.daysOfWeekMask, isoDay) || meal.timeInMillis <= nowEpochMillis) return@repeat
            val reminder = meal.clone() as Calendar
            reminder.add(Calendar.MINUTE, -schedule.notificationLeadMinutes)
            if (reminder.timeInMillis > nowEpochMillis) {
                return PlannedFeedingReminder(meal.timeInMillis, reminder.timeInMillis)
            }
        }
        error("No se encontró una próxima comida dentro de los próximos ocho días.")
    }

    fun isoWeekday(calendarDay: Int): Int = when (calendarDay) {
        Calendar.SUNDAY -> 7
        else -> calendarDay - 1
    }
}
