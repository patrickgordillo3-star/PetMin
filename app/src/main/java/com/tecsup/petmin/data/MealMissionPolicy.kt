package com.tecsup.petmin.data

/** Solo la comida vigente del día puede habilitar una apertura. */
object MealMissionPolicy {
    fun dueMeals(schedules: List<FeedingScheduleEntity>, now: Long): List<ScheduledMeal> {
        val today = FeedingCalendarPlanner.localDateEpochDay(now)
        val meals = FeedingCalendarPlanner.mealsForDate(schedules.filter { it.isActive }, today)
            .filter { it.scheduledAtEpochMillis <= now }
        val latest = meals.maxOfOrNull { it.scheduledAtEpochMillis } ?: return emptyList()
        return meals.filter { it.scheduledAtEpochMillis == latest }
    }

    fun isEligible(mission: FeedingOccurrenceEntity, schedules: List<FeedingScheduleEntity>, now: Long): Boolean =
        mission.missionStatus == "COMPLETED" && mission.correctAnswers == 5 && mission.questionCount == 5 &&
            dueMeals(schedules, now).any {
                it.schedule.id == mission.scheduleId && it.scheduledAtEpochMillis == mission.scheduledAtEpochMillis &&
                    it.schedule.amountGrams == mission.amountGrams
            }
}
