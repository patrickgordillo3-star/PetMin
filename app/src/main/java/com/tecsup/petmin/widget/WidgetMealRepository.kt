package com.tecsup.petmin.widget

import com.tecsup.petmin.data.FeedingReminderPlanner
import com.tecsup.petmin.data.FeedingScheduleDao
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.ScheduledMeal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import java.util.TimeZone

sealed interface WidgetMealState {
    data object SignedOut : WidgetMealState
    data class Ready(val meal: ScheduledMeal?) : WidgetMealState
    data object Error : WidgetMealState
}

/** Shares the calendar planner with the app; no device control or invented fallback data. */
class WidgetMealRepository(private val schedules: FeedingScheduleDao) {
    fun observe(): Flow<WidgetMealState> = flow {
        val clock = flow {
            while (true) { emit(System.currentTimeMillis()); delay(30_000) }
        }
        combine(schedules.observeSchedules(), clock) { rows, now ->
            WidgetMealState.Ready(nextMeal(rows, now)) as WidgetMealState
        }.collect { emit(it) }
    }.catch { emit(WidgetMealState.Error) }

    companion object {
        internal fun nextMeal(rows: List<FeedingScheduleEntity>, now: Long,
            zone: TimeZone = TimeZone.getDefault()): ScheduledMeal? = rows.asSequence()
            .filter { it.isActive }
            .mapNotNull { schedule ->
                try { ScheduledMeal(schedule, FeedingReminderPlanner.next(schedule, now, zone).scheduledAtEpochMillis) }
                catch (e: CancellationException) { throw e }
                catch (_: IllegalStateException) { null } // A one-time or bounded routine may have ended.
            }.minByOrNull { it.scheduledAtEpochMillis }
    }
}
