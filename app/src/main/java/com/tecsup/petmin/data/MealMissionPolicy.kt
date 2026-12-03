package com.tecsup.petmin.data

/** El reto identifica una comida concreta; el ESP32 arbitra reto y respaldo por horario. */
object MealMissionPolicy {
    fun challengeMeals(schedules: List<FeedingScheduleEntity>, now: Long): List<ScheduledMeal> {
        val today = FeedingCalendarPlanner.localDateEpochDay(now)
        val candidates = (0L..1L).flatMap { offset ->
            FeedingCalendarPlanner.mealsForDate(schedules.filter { it.isActive }, today + offset)
        }.filter { now >= it.scheduledAtEpochMillis - it.schedule.notificationLeadMinutes * 60_000L }
        val upcoming = candidates.filter { it.scheduledAtEpochMillis >= now }.sortedBy { it.scheduledAtEpochMillis }
        val past = candidates.filter { it.scheduledAtEpochMillis < now }.sortedByDescending { it.scheduledAtEpochMillis }
        return upcoming + past
    }

    fun dueMeals(schedules: List<FeedingScheduleEntity>, now: Long): List<ScheduledMeal> {
        val today = FeedingCalendarPlanner.localDateEpochDay(now)
        val meals = FeedingCalendarPlanner.mealsForDate(schedules.filter { it.isActive }, today)
            .filter { it.scheduledAtEpochMillis <= now }
        val latest = meals.maxOfOrNull { it.scheduledAtEpochMillis } ?: return emptyList()
        return meals.filter { it.scheduledAtEpochMillis == latest }
    }

    fun isEligible(mission: FeedingOccurrenceEntity, schedules: List<FeedingScheduleEntity>, now: Long): Boolean =
        mission.missionStatus == "COMPLETED" && mission.correctAnswers == 5 && mission.questionCount == 5 &&
            (mission.portionLevel != null && VisualPortion.isValid(mission.portionLevel)) &&
            challengeMeals(schedules, now).any {
                it.schedule.id == mission.scheduleId && it.scheduledAtEpochMillis == mission.scheduledAtEpochMillis &&
                    now <= it.scheduledAtEpochMillis + 30_000 &&
                    it.schedule.portionLevel == mission.portionLevel
            }
}
