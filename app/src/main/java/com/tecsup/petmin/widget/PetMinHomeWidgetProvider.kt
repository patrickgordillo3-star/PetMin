package com.tecsup.petmin.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.tecsup.petmin.MainActivity
import com.tecsup.petmin.R
import com.tecsup.petmin.data.FeedingReminderPlanner
import com.tecsup.petmin.data.PetMinDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PetMinHomeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val schedules = PetMinDatabase.getInstance(context).feedingScheduleDao().getAllSchedules()
                val now = System.currentTimeMillis()
                val nextMeal = schedules.asSequence()
                    .filter { it.isActive }
                    .mapNotNull { schedule -> runCatching { schedule to FeedingReminderPlanner.next(schedule, now) }.getOrNull() }
                    .minByOrNull { it.second.scheduledAtEpochMillis }

                appWidgetIds.forEach { id ->
                    val views = RemoteViews(context.packageName, R.layout.widget_petmin_home)
                    if (nextMeal == null) {
                        views.setTextViewText(R.id.widget_meal_name, "Aún no hay horario")
                        views.setTextViewText(R.id.widget_meal_time, "Pide ayuda a un adulto para programarlo.")
                    } else {
                        val (schedule, planned) = nextMeal
                        views.setTextViewText(R.id.widget_meal_name, schedule.name)
                        val date = SimpleDateFormat("EEE d MMM · HH:mm", Locale.forLanguageTag("es-PE"))
                            .format(Date(planned.scheduledAtEpochMillis))
                        views.setTextViewText(R.id.widget_meal_time, date.replaceFirstChar { it.uppercase() })
                    }
                    bindOpenPetMin(context, id, views)
                    manager.updateAppWidget(id, views)
                }
            } catch (_: Exception) {
                appWidgetIds.forEach { id ->
                    val views = RemoteViews(context.packageName, R.layout.widget_petmin_home)
                    views.setTextViewText(R.id.widget_meal_name, "Abre PetMin para actualizar")
                    views.setTextViewText(R.id.widget_meal_time, "Consulta el próximo horario en la app.")
                    bindOpenPetMin(context, id, views)
                    manager.updateAppWidget(id, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun bindOpenPetMin(context: Context, widgetId: Int, views: RemoteViews) {
        val openApp = PendingIntent.getActivity(
            context,
            widgetId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_petmin_root, openApp)
        views.setOnClickPendingIntent(R.id.widget_open_app, openApp)
    }

    companion object {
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
