package com.tecsup.petmin.data

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class CalendarGridDay(val epochDay: Long, val belongsToMonth: Boolean)
data class ScheduledMeal(val schedule: FeedingScheduleEntity, val scheduledAtEpochMillis: Long)
data class CalendarDateParts(val year: Int, val month: Int, val day: Int)
data class FeedingDailySummary(val mealCount: Int, val activeScheduledGrams: Int, val hasVisualPortions: Boolean = false)

/** Date-only calendar helpers. Dates are stored as UTC epoch days, while meal times use local time. */
object FeedingCalendarPlanner {
    private const val MILLIS_PER_DAY = 86_400_000L
    private val utc: TimeZone get() = TimeZone.getTimeZone("UTC")

    fun today(timeZone: TimeZone = TimeZone.getDefault()): Long = dateKey(Calendar.getInstance(timeZone))

    fun localDateEpochDay(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long =
        dateKey(Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis })

    fun dateEpochDay(year: Int, monthZeroBased: Int, day: Int): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, monthZeroBased, day, 0, 0, 0)
        }.timeInMillis / MILLIS_PER_DAY

    fun dateParts(epochDay: Long): CalendarDateParts {
        val date = Calendar.getInstance(utc).apply { timeInMillis = epochDay * MILLIS_PER_DAY }
        return CalendarDateParts(date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH))
    }

    fun addDays(epochDay: Long, days: Int): Long = epochDay + days

    fun addMonths(epochDay: Long, months: Int): Long {
        val parts = dateParts(startOfMonth(epochDay))
        val month = Calendar.getInstance(utc).apply {
            clear()
            set(parts.year, parts.month, 1)
            add(Calendar.MONTH, months)
        }
        return dateEpochDay(month.get(Calendar.YEAR), month.get(Calendar.MONTH), 1)
    }

    fun startOfMonth(epochDay: Long): Long {
        val parts = dateParts(epochDay)
        return dateEpochDay(parts.year, parts.month, 1)
    }

    /** A fixed six-week grid keeps the calendar height stable as users change months. Monday is first. */
    fun monthGrid(monthEpochDay: Long): List<CalendarGridDay> {
        val start = startOfMonth(monthEpochDay)
        val firstDay = isoWeekday(start)
        val firstCell = start - (firstDay - 1)
        val month = dateParts(start).month
        return (0 until 42).map { offset ->
            val date = firstCell + offset
            CalendarGridDay(date, dateParts(date).month == month && dateParts(date).year == dateParts(start).year)
        }
    }

    fun isoWeekday(epochDay: Long): Int {
        val day = Calendar.getInstance(utc).apply { timeInMillis = epochDay * MILLIS_PER_DAY }.get(Calendar.DAY_OF_WEEK)
        return FeedingReminderPlanner.isoWeekday(day)
    }

    fun occursOn(schedule: FeedingScheduleEntity, epochDay: Long): Boolean {
        if (schedule.startDateEpochDay != null && epochDay < schedule.startDateEpochDay) return false
        if (schedule.endDateEpochDay != null && epochDay > schedule.endDateEpochDay) return false
        return if (schedule.isOneTime) schedule.startDateEpochDay == epochDay
        else DayOfWeekMask.contains(schedule.daysOfWeekMask, isoWeekday(epochDay))
    }

    fun mealsForDate(
        schedules: List<FeedingScheduleEntity>,
        epochDay: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<ScheduledMeal> {
        val parts = dateParts(epochDay)
        return schedules.filter { occursOn(it, epochDay) }.map { schedule ->
            val time = Calendar.getInstance(timeZone).apply {
                clear()
                set(parts.year, parts.month, parts.day, schedule.timeMinutes / 60, schedule.timeMinutes % 60, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            ScheduledMeal(schedule, time)
        }.sortedBy { it.scheduledAtEpochMillis }
    }

    /** Counts every scheduled meal and totals grams only for routines currently active. */
    fun dailySummary(meals: List<ScheduledMeal>): FeedingDailySummary = FeedingDailySummary(
        mealCount = meals.size,
        activeScheduledGrams = meals.filter { it.schedule.isActive }.sumOf { it.schedule.amountGrams ?: 0 },
        hasVisualPortions = meals.any { it.schedule.isActive && it.schedule.portionLevel != null }
    )

    fun hasOccurrenceBetween(schedule: FeedingScheduleEntity, fromEpochDay: Long, toEpochDay: Long): Boolean {
        val start = maxOf(fromEpochDay, schedule.startDateEpochDay ?: fromEpochDay)
        val end = minOf(toEpochDay, schedule.endDateEpochDay ?: toEpochDay)
        if (start > end) return false
        if (schedule.isOneTime) return schedule.startDateEpochDay?.let { it in start..end } == true
        // Any selected weekday repeats within seven days; shorter ranges are checked directly.
        if (end - start >= 6 && schedule.daysOfWeekMask != 0) return true
        return (start..end).any { occursOn(schedule, it) }
    }

    fun formatDate(epochDay: Long, locale: Locale = Locale.forLanguageTag("es-PE")): String {
        val parts = dateParts(epochDay)
        val calendar = Calendar.getInstance(utc).apply { clear(); set(parts.year, parts.month, parts.day) }
        return java.text.SimpleDateFormat("EEEE d 'de' MMMM", locale).apply { timeZone = utc }.format(calendar.time)
    }

    private fun dateKey(calendar: Calendar): Long {
        val local = Calendar.getInstance(calendar.timeZone).apply { timeInMillis = calendar.timeInMillis }
        return dateEpochDay(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }
}
