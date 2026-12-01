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
                val dao = PetMinDatabase.getInstance(context).feedingScheduleDao()
                val saved = dao.getById(scheduleId) ?: return@launch
                if (!saved.isActive) return@launch
                val now = System.currentTimeMillis()
                if (!FeedingReminderPlanner.canDeliver(saved, scheduledAt, now)) {
                    PetMinReminderScheduler(context).schedule(saved, now)
                    return@launch
                }
                if (!NotificationManagerCompat.from(context).areNotificationsEnabled() ||
                    (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                ) {
                    PetMinReminderScheduler(context).schedule(saved, now)
                    return@launch
                }
                FeedingReminderDeliveryStore(context, accountUid).deliverOnce(scheduleId, scheduledAt) {
                    showNotification(context, accountUid, scheduleId, scheduledAt, saved.amountGrams, now)
                }
                // One-time meals consume their alarm; recurring routines plan their next selected day.
                if (accountUid != com.tecsup.petmin.data.auth.AccountStorage.activeUid(context)) return@launch
                if (saved.isOneTime) PetMinReminderScheduler(context).cancel(saved.id)
                else PetMinReminderScheduler(context).schedule(saved, now)
            } catch (failure: Exception) {
                android.util.Log.w("PetMinReminder", "No se pudo comprobar el aviso guardado.", failure)
            } finally {
                pending.finish()
            }
        }
    }

    private fun showNotification(context: Context, accountUid: String, scheduleId: Long, scheduledAt: Long, amount: Int?, now: Long) {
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
        val occurrenceId = FeedingOccurrenceEntity.idFor(scheduleId, scheduledAt)
        val occurrenceNotificationId = "$accountUid:$occurrenceId".hashCode()
        val contentIntent = PendingIntent.getActivity(context, occurrenceNotificationId, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val time = java.text.SimpleDateFormat("dd/MM · HH:mm", java.util.Locale.getDefault()).format(java.util.Date(scheduledAt))
        val upcoming = now < scheduledAt
        val notification = NotificationCompat.Builder(context, PetMinReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_petmin)
            .setContentTitle(if (upcoming) "¡Tu reto ya está listo!" else "¡Hay un reto listo!")
            .setContentText(if (upcoming) "Ya puedes hacer el reto. La comida está programada para el $time." else "Llegó el horario de tu desafío del $time.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                if (upcoming) "Ya puedes hacer el reto. La comida está programada para el $time. Ábrelo y aprende con tu familia. Completar el reto puede abrir esta comida antes; el horario confirmado queda como respaldo."
                else "Abre PetMin y toca el botón «¡Reto listo!» para comenzar las preguntas con tu familia."
            ))
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        if (accountUid == com.tecsup.petmin.data.auth.AccountStorage.activeUid(context) &&
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)) {
            NotificationManagerCompat.from(context).notify(occurrenceNotificationId, notification)
        }
    }

}

class FeedingReminderRestoreReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED)) return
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
