package com.tecsup.petmin.activities

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class PetActivityReminder(
    val id: Long,
    val title: String,
    val type: PetActivityType,
    val hour: Int,
    val minute: Int,
    val calendarEventId: Long? = null
) {
    fun formattedTime(): String = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
}

class PetActivityRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("petmin_activities_store", Context.MODE_PRIVATE)

    fun loadActivities(): List<PetActivityReminder> {
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        val array = JSONArray(raw)
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val typeName = obj.optString("type", PetActivityType.PASEO.name)
                val type = runCatching { PetActivityType.valueOf(typeName) }.getOrDefault(PetActivityType.PASEO)
                val eventId = obj.optLong("calendarEventId", -1L).takeIf { it > 0L }
                add(
                    PetActivityReminder(
                        id = obj.getLong("id"),
                        title = obj.getString("title"),
                        type = type,
                        hour = obj.getInt("hour"),
                        minute = obj.getInt("minute"),
                        calendarEventId = eventId
                    )
                )
            }
        }.sortedWith(compareBy({ it.hour }, { it.minute }))
    }

    fun addOrUpdateActivity(item: PetActivityReminder): List<PetActivityReminder> {
        val syncedEventId = upsertGoogleCalendarEvent(item)
        val finalItem = item.copy(calendarEventId = syncedEventId ?: item.calendarEventId)

        val current = loadActivities().toMutableList()
        val index = current.indexOfFirst { it.id == finalItem.id }
        if (index >= 0) current[index] = finalItem else current.add(finalItem)

        saveAll(current)
        scheduleFloatingBubbleAlarm(finalItem)
        return loadActivities()
    }

    fun syncSingleToCalendar(item: PetActivityReminder): List<PetActivityReminder> {
        return addOrUpdateActivity(item)
    }

    fun deleteActivity(item: PetActivityReminder): List<PetActivityReminder> {
        cancelFloatingBubbleAlarm(item.id)
        item.calendarEventId?.let { deleteGoogleCalendarEvent(it) }
        val updated = loadActivities().filterNot { it.id == item.id }
        saveAll(updated)
        return updated
    }

    private fun saveAll(list: List<PetActivityReminder>) {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("type", item.type.name)
                    put("hour", item.hour)
                    put("minute", item.minute)
                    put("calendarEventId", item.calendarEventId ?: -1L)
                }
            )
        }
        prefs.edit().putString(KEY_ITEMS, array.toString()).apply()
    }

    fun hasCalendarPermission(): Boolean {
        val read = ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        val write = ContextCompat.checkSelfPermission(appContext, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED
        return read && write
    }

    private fun upsertGoogleCalendarEvent(item: PetActivityReminder): Long? {
        if (!hasCalendarPermission()) return null
        val calendarId = findPrimaryGoogleCalendarId() ?: return null
        val startMillis = nextTriggerMillis(item.hour, item.minute)

        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, "PetMin · ${item.title}")
            put(CalendarContract.Events.DESCRIPTION, "Recordatorio de actividad (${item.type.label}) en PetMin.")
            put(CalendarContract.Events.DTSTART, startMillis)
            put(CalendarContract.Events.DTEND, startMillis + 20 * 60_000L)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
        }

        val existingId = item.calendarEventId
        if (existingId != null && existingId > 0L) {
            val updateUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existingId)
            val rows = runCatching { appContext.contentResolver.update(updateUri, values, null, null) }.getOrDefault(0)
            if (rows > 0) return existingId
        }

        val insertedUri = runCatching {
            appContext.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
        }.getOrNull() ?: return null
        val newEventId = insertedUri.lastPathSegment?.toLongOrNull() ?: return null

        val reminderValues = ContentValues().apply {
            put(CalendarContract.Reminders.EVENT_ID, newEventId)
            put(CalendarContract.Reminders.MINUTES, 5)
            put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
        }
        runCatching { appContext.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, reminderValues) }
        return newEventId
    }

    private fun deleteGoogleCalendarEvent(eventId: Long) {
        if (!hasCalendarPermission()) return
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        runCatching { appContext.contentResolver.delete(uri, null, null) }
    }

    private fun findPrimaryGoogleCalendarId(): Long? {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.ACCOUNT_TYPE,
            CalendarContract.Calendars.IS_PRIMARY
        )
        val selection = "${CalendarContract.Calendars.VISIBLE} = 1 AND " +
                "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ${CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR}"
        var fallback: Long? = null
        appContext.contentResolver.query(CalendarContract.Calendars.CONTENT_URI, projection, selection, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val type = c.getString(1).orEmpty()
                val primary = c.getInt(2) == 1
                if (type == "com.google" && primary) return id
                if (type == "com.google" && fallback == null) fallback = id
                if (fallback == null) fallback = id
            }
        }
        return fallback
    }

    fun scheduleFloatingBubbleAlarm(item: PetActivityReminder) {
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(appContext, PetActivityAlarmReceiver::class.java).apply {
            putExtra(FloatingPetBubbleService.EXTRA_TITLE, item.title)
            putExtra(FloatingPetBubbleService.EXTRA_TYPE, item.type.name)
            putExtra(FloatingPetBubbleService.EXTRA_TIME, item.formattedTime())
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            (item.id % Int.MAX_VALUE).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = nextTriggerMillis(item.hour, item.minute)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    private fun cancelFloatingBubbleAlarm(id: Long) {
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(appContext, PetActivityAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            (id % Int.MAX_VALUE).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    private fun nextTriggerMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    companion object {
        private const val KEY_ITEMS = "pet_activity_items_v1"
    }
}
