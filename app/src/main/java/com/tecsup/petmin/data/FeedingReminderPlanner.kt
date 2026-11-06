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
            val reminder = meal.clone() as Calendar
            // El juego se anuncia a la hora real de la comida; se conserva el campo legacy en Room.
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
