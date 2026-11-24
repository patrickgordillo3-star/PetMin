package com.tecsup.petmin.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.tecsup.petmin.MainActivity
import com.tecsup.petmin.R
import com.tecsup.petmin.data.FeedingReminderPlanner
import com.tecsup.petmin.data.PetMinDatabase
import com.tecsup.petmin.data.ScheduledMeal
import com.tecsup.petmin.data.VisualPortion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PetMinHomeWidgetProvider : AppWidgetProvider() {
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        onUpdate(context, manager, intArrayOf(appWidgetId))
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val schedules = PetMinDatabase.getInstance(context).feedingScheduleDao().getAllSchedules()
                val now = System.currentTimeMillis()
                val nextMeal = schedules.asSequence()
                    .filter { it.isActive }
                    .mapNotNull { schedule -> runCatching {
                        ScheduledMeal(schedule, FeedingReminderPlanner.next(schedule, now).scheduledAtEpochMillis)
                    }.getOrNull() }
                    .minByOrNull { it.scheduledAtEpochMillis }
                appWidgetIds.forEach { id ->
                    manager.updateAppWidget(id, createViews(context, id, nextMeal, isCompact(context, manager, id)))
                }
            } catch (_: Exception) {
                appWidgetIds.forEach { id ->
                    manager.updateAppWidget(id, createViews(context, id, null, isCompact(context, manager, id), loadFailed = true))
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun isCompact(context: Context, manager: AppWidgetManager, widgetId: Int): Boolean {
        val options = manager.getAppWidgetOptions(widgetId)
        val fontScale = context.resources.configuration.fontScale
        return options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) < 280 ||
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) < 240 * fontScale
    }

    companion object {
        const val EXTRA_OPEN_FEEDING = "com.tecsup.petmin.widget.OPEN_FEEDING"

        internal fun createViews(context: Context, widgetId: Int, meal: ScheduledMeal?, compact: Boolean, loadFailed: Boolean = false): RemoteViews {
            val views = RemoteViews(context.packageName,
                if (compact) R.layout.widget_petmin_compact else R.layout.widget_petmin_home)
            val name: String
            val time: String
            val portion: String
            when {
                loadFailed -> {
                    name = context.getString(R.string.widget_error)
                    time = context.getString(R.string.widget_error_detail)
                    portion = ""
                }
                meal == null -> {
                    name = context.getString(R.string.widget_empty)
                    time = context.getString(R.string.widget_empty_detail)
                    portion = context.getString(R.string.widget_empty_portion)
                }
                else -> {
                    name = meal.schedule.name
                    time = SimpleDateFormat("EEE d MMM · HH:mm", Locale.forLanguageTag("es-PE"))
                        .format(Date(meal.scheduledAtEpochMillis)).replaceFirstChar { it.uppercase() }
                    portion = VisualPortion.description(meal.schedule.amountGrams, meal.schedule.portionLevel)
                }
            }
            views.setTextViewText(R.id.widget_meal_name, name)
            views.setTextViewText(R.id.widget_meal_time, time)
            views.setTextViewText(R.id.widget_meal_portion, portion)
            if (compact && context.resources.configuration.fontScale > 1.2f) {
                views.setViewVisibility(R.id.widget_header, View.GONE)
            }
            views.setContentDescription(R.id.widget_petmin_root, listOf(name, time, portion).filter { it.isNotBlank() }.joinToString(". "))
            val openApp = PendingIntent.getActivity(context, widgetId,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(EXTRA_OPEN_FEEDING, true)
                }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_petmin_root, openApp)
            views.setOnClickPendingIntent(R.id.widget_open_app, openApp)
            return views
        }

        fun requestUpdate(context: Context) {
            val provider = ComponentName(context, PetMinHomeWidgetProvider::class.java)
            val ids = AppWidgetManager.getInstance(context).getAppWidgetIds(provider)
            if (ids.isEmpty()) return
            context.sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
                component = provider
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            })
        }
    }
}
