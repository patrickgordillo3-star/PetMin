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
    private val accountUid = com.tecsup.petmin.data.auth.AccountStorage.activeUid(context)
    override fun schedule(schedule: FeedingScheduleEntity, nowEpochMillis: Long): Boolean {
        if (accountUid == null || accountUid != com.tecsup.petmin.data.auth.AccountStorage.activeUid(context) || !schedule.isActive || !canPostNotifications()) {
            cancel(schedule.id)
            return false
        }
        val planned = runCatching {
            FeedingReminderPlanner.nextToNotify(schedule, nowEpochMillis,
                FeedingReminderDeliveryStore(context, accountUid).lastNotifiedAt(schedule.id))
        }.getOrElse {
            cancelAlarm(schedule.id)
            return true
        }
        val pending = alarmPendingIntent(schedule.id, planned.scheduledAtEpochMillis, schedule.amountGrams)
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        if (FeedingNotificationAccess.exactAlarmsAllowed(context)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, planned.reminderAtEpochMillis, pending)
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, planned.reminderAtEpochMillis, pending)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, planned.reminderAtEpochMillis, pending)
        }
        return true
    }

    override fun cancel(scheduleId: Long) {
        cancelAlarm(scheduleId)
        accountUid?.let { uid ->
            val manager = context.getSystemService(android.app.NotificationManager::class.java)
            manager.activeNotifications.filter { it.tag == FeedingNotificationPolicy.tag(uid, scheduleId) }
                .forEach { manager.cancel(it.tag, it.id) }
        }
    }

    internal fun cancelAlarm(scheduleId: Long) {
        context.getSystemService(AlarmManager::class.java).cancel(alarmPendingIntent(scheduleId, 0L, 0))
    }

    override fun dismissOccurrence(scheduleId: Long, scheduledAt: Long) {
        val uid = accountUid ?: return
        val manager = NotificationManagerCompat.from(context)
        val id = FeedingNotificationPolicy.id(uid, scheduleId, scheduledAt)
        manager.cancel(FeedingNotificationPolicy.tag(uid, scheduleId), id)
        manager.cancel(id) // Also retire an untagged reminder from the previous app version.
    }

    private fun canPostNotifications(): Boolean = FeedingNotificationAccess.notificationsEnabled(context)

    private fun alarmPendingIntent(scheduleId: Long, mealAt: Long, amount: Int?): PendingIntent {
        val intent = Intent(context, FeedingReminderReceiver::class.java).apply {
            action = ACTION_FEEDING_REMINDER
            data = android.net.Uri.Builder().scheme("petmin").authority("feeding-reminder")
                .appendPath(accountUid ?: "signed-out").appendPath(scheduleId.toString()).build()
            putExtra(EXTRA_ACCOUNT_UID, accountUid)
            putExtra(EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(EXTRA_SCHEDULED_AT, mealAt)
            amount?.let { putExtra(EXTRA_AMOUNT_GRAMS, it) }
        }
        return PendingIntent.getBroadcast(context, scheduleId.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val CHANNEL_ID = "petmin_feeding_missions"
        const val EXTRA_ACCOUNT_UID = "com.tecsup.petmin.ACCOUNT_UID"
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
        if (intent.action != PetMinReminderScheduler.ACTION_FEEDING_REMINDER) return
        val accountUid = intent.getStringExtra(PetMinReminderScheduler.EXTRA_ACCOUNT_UID) ?: return
        if (accountUid != com.tecsup.petmin.data.auth.AccountStorage.activeUid(context)) return
        val scheduleId = intent.getLongExtra(PetMinReminderScheduler.EXTRA_SCHEDULE_ID, -1L)
        val scheduledAt = intent.getLongExtra(PetMinReminderScheduler.EXTRA_SCHEDULED_AT, -1L)
        if (scheduleId < 0L || scheduledAt < 0L) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (accountUid != com.tecsup.petmin.data.auth.AccountStorage.activeUid(context)) return@launch
                val database = PetMinDatabase.getInstance(context)
                val dao = database.feedingScheduleDao()
                val saved = dao.getById(scheduleId) ?: return@launch
                if (!saved.isActive) return@launch
                val now = System.currentTimeMillis()
                if (!FeedingReminderPlanner.canDeliver(saved, scheduledAt, now)) {
                    PetMinReminderScheduler(context).schedule(saved, now)
                    return@launch
                }
                val occurrence = database.feedingOccurrenceDao().get(FeedingOccurrenceEntity.idFor(scheduleId, scheduledAt))
                if (!FeedingNotificationPolicy.shouldNotify(scheduledAt, now, occurrence?.missionStatus == "COMPLETED")) {
                    FeedingReminderDeliveryStore(context, accountUid).deliverOnce(scheduleId, scheduledAt) { }
                    val scheduler = PetMinReminderScheduler(context)
                    scheduler.dismissOccurrence(scheduleId, scheduledAt)
                    if (saved.isOneTime) scheduler.cancel(saved.id) else scheduler.schedule(saved, now)
                    return@launch
                }
                if (!FeedingNotificationAccess.notificationsEnabled(context)) {
                    PetMinReminderScheduler(context).schedule(saved, now)
                    return@launch
                }
                FeedingReminderDeliveryStore(context, accountUid).deliverOnce(scheduleId, scheduledAt) {
                    showNotification(context, accountUid, saved, scheduledAt, now)
                }
                // One-time meals consume their alarm; recurring routines plan their next selected day.
                if (accountUid != com.tecsup.petmin.data.auth.AccountStorage.activeUid(context)) return@launch
                if (saved.isOneTime) PetMinReminderScheduler(context).cancelAlarm(saved.id)
                else PetMinReminderScheduler(context).schedule(saved, now)
            } catch (failure: Exception) {
                android.util.Log.w("PetMinReminder", "No se pudo comprobar el aviso guardado.", failure)
            } finally {
                pending.finish()
            }
        }
    }

    private fun showNotification(context: Context, accountUid: String, schedule: FeedingScheduleEntity, scheduledAt: Long, now: Long) {
        val scheduleId = schedule.id
        val amount = schedule.amountGrams
        if (accountUid != com.tecsup.petmin.data.auth.AccountStorage.activeUid(context)) return
        val manager = context.getSystemService(android.app.NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(android.app.NotificationChannel(
                PetMinReminderScheduler.CHANNEL_ID,
                "Misiones de alimentación",
                android.app.NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Avisos al habilitar los retos, según la anticipación elegida" })
        }
        val launch = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            data = android.net.Uri.Builder().scheme("petmin").authority("mission").appendPath(accountUid)
                .appendPath(scheduleId.toString()).appendPath(scheduledAt.toString()).build()
            putExtra(PetMinReminderScheduler.EXTRA_ACCOUNT_UID, accountUid)
            putExtra(PetMinReminderScheduler.EXTRA_MISSION_ID, "${scheduleId}_$scheduledAt")
            putExtra(PetMinReminderScheduler.EXTRA_MISSION_SCHEDULED_AT, scheduledAt)
            amount?.let { putExtra(PetMinReminderScheduler.EXTRA_MISSION_AMOUNT_GRAMS, it) }
            putExtra(PetMinReminderScheduler.EXTRA_SCHEDULE_ID, scheduleId)
        }
        val occurrenceNotificationId = FeedingNotificationPolicy.id(accountUid, scheduleId, scheduledAt)
        val contentIntent = PendingIntent.getActivity(context, occurrenceNotificationId, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val time = java.text.SimpleDateFormat("dd/MM · HH:mm", java.util.Locale.getDefault()).format(java.util.Date(scheduledAt))
        val upcoming = now < scheduledAt
        val notification = NotificationCompat.Builder(context, PetMinReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_petmin)
            .setContentTitle(if (upcoming) "¡Tu reto ya está listo!" else "¡Hay un reto listo!")
            .setContentText("${schedule.name} · $time. Toca para comenzar las preguntas.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "${schedule.name} está programada para el $time. El reto ya está disponible: aprende con tu familia. " +
                    "Completarlo puede solicitar la apertura de esta comida. Si el horario está confirmado en el ESP32, queda como respaldo automático."
            ))
            .setColor(0xFF2166CE.toInt())
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .addAction(0, "Hacer el reto", contentIntent)
            .setTimeoutAfter((FeedingNotificationPolicy.expiresAt(scheduledAt) - now).coerceAtLeast(1L))
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        if (accountUid == com.tecsup.petmin.data.auth.AccountStorage.activeUid(context) &&
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)) {
            NotificationManagerCompat.from(context).notify(FeedingNotificationPolicy.tag(accountUid, scheduleId), occurrenceNotificationId, notification)
        }
    }

}

class FeedingReminderRestoreReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED,
                AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)) return
        if (com.tecsup.petmin.data.auth.AccountStorage.activeUid(context) == null) return
        val pending = goAsync()
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try {
                val schedules = PetMinDatabase.getInstance(context).feedingScheduleDao().observeSchedules().first()
                val scheduler = PetMinReminderScheduler(context)
                schedules.filter { it.isActive }.forEach(scheduler::schedule)
            } catch (failure: Exception) {
                android.util.Log.w("PetMinReminder", "No se pudo comprobar el aviso guardado.", failure)
            } finally {
                pending.finish()
            }
        }
    }
}
