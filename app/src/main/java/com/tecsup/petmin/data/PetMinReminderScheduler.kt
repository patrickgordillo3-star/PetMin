package com.tecsup.petmin.data

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tecsup.petmin.MainActivity
import com.tecsup.petmin.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PetMinReminderScheduler(private val context: Context) : FeedingReminderScheduler {
    override fun schedule(schedule: FeedingScheduleEntity, nowEpochMillis: Long): Boolean {
        if (!schedule.isActive || !canPostNotifications()) {
            cancel(schedule.id)
            return false
        }
        val planned = runCatching { FeedingReminderPlanner.next(schedule, nowEpochMillis) }.getOrElse {
            cancel(schedule.id)
            return true
        }
        val pending = alarmPendingIntent(schedule.id, planned.scheduledAtEpochMillis, schedule.amountGrams)
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, planned.reminderAtEpochMillis, pending)
        return true
    }

    override fun cancel(scheduleId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        alarmManager.cancel(alarmPendingIntent(scheduleId, 0L, 0))
    }

    private fun canPostNotifications(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    private fun alarmPendingIntent(scheduleId: Long, mealAt: Long, amount: Int): PendingIntent {
        val intent = Intent(context, FeedingReminderReceiver::class.java).apply {
            action = ACTION_FEEDING_REMINDER
            data = android.net.Uri.parse("petmin://feeding-reminder/$scheduleId")
            putExtra(EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(EXTRA_SCHEDULED_AT, mealAt)
            putExtra(EXTRA_AMOUNT_GRAMS, amount)
        }
        return PendingIntent.getBroadcast(context, scheduleId.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val CHANNEL_ID = "petmin_feeding_missions"
        const val ACTION_FEEDING_REMINDER = "com.tecsup.petmin.FEEDING_REMINDER"
        const val EXTRA_SCHEDULE_ID = "com.tecsup.petmin.SCHEDULE_ID"
        const val EXTRA_SCHEDULED_AT = "com.tecsup.petmin.SCHEDULED_AT"
        const val EXTRA_AMOUNT_GRAMS = "com.tecsup.petmin.AMOUNT_GRAMS"
        const val EXTRA_MISSION_ID = "com.tecsup.petmin.MISSION_ID"
        const val EXTRA_MISSION_SCHEDULED_AT = "com.tecsup.petmin.MISSION_SCHEDULED_AT"
        const val EXTRA_MISSION_AMOUNT_GRAMS = "com.tecsup.petmin.MISSION_AMOUNT_GRAMS"
    }
}

class FeedingReminderReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val scheduleId = intent.getLongExtra(PetMinReminderScheduler.EXTRA_SCHEDULE_ID, -1L)
        val scheduledAt = intent.getLongExtra(PetMinReminderScheduler.EXTRA_SCHEDULED_AT, -1L)
        val amount = intent.getIntExtra(PetMinReminderScheduler.EXTRA_AMOUNT_GRAMS, 0)
        if (scheduleId < 0L || scheduledAt < 0L || amount <= 0) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = PetMinDatabase.getInstance(context).feedingScheduleDao()
                val saved = dao.getById(scheduleId) ?: return@launch
                if (!saved.isActive) return@launch
                val now = System.currentTimeMillis()
                val selectedDate = FeedingCalendarPlanner.localDateEpochDay(scheduledAt)
                if (saved.timeMinutes != localMinutes(scheduledAt) || !FeedingCalendarPlanner.occursOn(saved, selectedDate) || scheduledAt > now || selectedDate != FeedingCalendarPlanner.localDateEpochDay(now)) {
                    PetMinReminderScheduler(context).schedule(saved, now)
                    return@launch
                }
                if (!NotificationManagerCompat.from(context).areNotificationsEnabled() ||
                    (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                ) {
                    PetMinReminderScheduler(context).schedule(saved, now)
                    return@launch
                }
                PetMinDatabase.getInstance(context).feedingOccurrenceDao().insertIfAbsent(
                    FeedingOccurrenceEntity(
                        occurrenceId = FeedingOccurrenceEntity.idFor(scheduleId, scheduledAt),
                        scheduleId = scheduleId,
                        scheduledAtEpochMillis = scheduledAt,
                        amountGrams = saved.amountGrams
                    )
                )
                showNotification(context, scheduleId, scheduledAt, saved.amountGrams)
                // One-time meals consume their alarm; recurring routines plan their next selected day.
                if (saved.isOneTime) PetMinReminderScheduler(context).cancel(saved.id)
                else PetMinReminderScheduler(context).schedule(saved, now)
            } finally {
                pending.finish()
            }
        }
    }

    private fun showNotification(context: Context, scheduleId: Long, scheduledAt: Long, amount: Int) {
        val manager = context.getSystemService(android.app.NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(android.app.NotificationChannel(
                PetMinReminderScheduler.CHANNEL_ID,
                "Misiones de alimentación",
                android.app.NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Cuestionarios a la hora de las comidas" })
        }
        val launch = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(PetMinReminderScheduler.EXTRA_MISSION_ID, "${scheduleId}_$scheduledAt")
            putExtra(PetMinReminderScheduler.EXTRA_MISSION_SCHEDULED_AT, scheduledAt)
            putExtra(PetMinReminderScheduler.EXTRA_MISSION_AMOUNT_GRAMS, amount)
            putExtra(PetMinReminderScheduler.EXTRA_SCHEDULE_ID, scheduleId)
        }
        val occurrenceId = FeedingOccurrenceEntity.idFor(scheduleId, scheduledAt)
        val occurrenceNotificationId = occurrenceId.hashCode()
        val contentIntent = PendingIntent.getActivity(context, occurrenceNotificationId, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val time = java.text.SimpleDateFormat("H:mm", java.util.Locale.getDefault()).format(java.util.Date(scheduledAt))
        val notification = NotificationCompat.Builder(context, PetMinReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_petmin)
            .setContentTitle("¡PetMin tiene una misión para ti!")
            .setContentText("Llegó la comida de las $time. Responde las preguntas para solicitar la apertura del servo.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Responde correctamente las cinco preguntas de la comida de las $time para solicitar la apertura del servo."))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(context).notify(occurrenceNotificationId, notification)
        }
    }

    private fun localMinutes(epochMillis: Long): Int = java.util.Calendar.getInstance().run {
        timeInMillis = epochMillis
        get(java.util.Calendar.HOUR_OF_DAY) * 60 + get(java.util.Calendar.MINUTE)
    }
}

class FeedingReminderRestoreReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try {
                val schedules = PetMinDatabase.getInstance(context).feedingScheduleDao().observeSchedules().first()
                val scheduler = PetMinReminderScheduler(context)
                schedules.filter { it.isActive }.forEach(scheduler::schedule)
            } finally {
                pending.finish()
            }
        }
    }
}
