package com.tecsup.petmin.data

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class DeviceCalendarSyncManager(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("petmin_calendar_sync", Context.MODE_PRIVATE)

    var isSyncEnabled: Boolean
        get() = prefs.getBoolean(KEY_SYNC_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_SYNC_ENABLED, value).apply()

    fun hasCalendarPermission(): Boolean {
        val readGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        val writeGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.WRITE_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        return readGranted && writeGranted
    }

    fun syncAll(schedules: List<FeedingScheduleEntity>) {
        if (!isSyncEnabled || !hasCalendarPermission()) return
        schedules.forEach { syncSchedule(it) }
    }

    fun syncSchedule(schedule: FeedingScheduleEntity) {
        if (!isSyncEnabled || !hasCalendarPermission()) return

        if (!schedule.isActive) {
            removeScheduleEvent(schedule.id)
            return
        }

        val calendarId = findPrimaryGoogleCalendarId() ?: return
        val startMillis = computeStartMillis(schedule)
        val timeZoneId = TimeZone.getDefault().id
        val description = buildString {
            append("Porción: ${VisualPortion.description(schedule.amountGrams, schedule.portionLevel)}\n")
            append("Reto educativo disponible ${schedule.notificationLeadMinutes} min antes en PetMin.")
        }

        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, "PetMin · ${schedule.name}")
            put(CalendarContract.Events.DESCRIPTION, description)
            put(CalendarContract.Events.DTSTART, startMillis)
            put(CalendarContract.Events.EVENT_TIMEZONE, timeZoneId)

            if (schedule.isOneTime) {
                put(CalendarContract.Events.DTEND, startMillis + 15 * 60_000L)
                putNull(CalendarContract.Events.RRULE)
                putNull(CalendarContract.Events.DURATION)
            } else {
                putNull(CalendarContract.Events.DTEND)
                put(CalendarContract.Events.DURATION, "PT15M")
                put(CalendarContract.Events.RRULE, buildRRule(schedule))
            }
        }

        val existingEventId = prefs.getLong(eventKey(schedule.id), -1L)
        if (existingEventId > 0L && eventExists(existingEventId)) {
            val updateUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existingEventId)
            appContext.contentResolver.update(updateUri, values, null, null)
            upsertReminder(existingEventId, schedule.notificationLeadMinutes)
        } else {
            val insertedUri = appContext.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            val newEventId = insertedUri?.lastPathSegment?.toLongOrNull() ?: return
            prefs.edit().putLong(eventKey(schedule.id), newEventId).apply()
            upsertReminder(newEventId, schedule.notificationLeadMinutes)
        }
    }

    fun removeScheduleEvent(scheduleId: Long) {
        val existingEventId = prefs.getLong(eventKey(scheduleId), -1L)
        if (existingEventId > 0L && hasCalendarPermission()) {
            val deleteUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existingEventId)
            runCatching { appContext.contentResolver.delete(deleteUri, null, null) }
        }
        prefs.edit().remove(eventKey(scheduleId)).apply()
    }

    private fun findPrimaryGoogleCalendarId(): Long? {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.ACCOUNT_TYPE,
            CalendarContract.Calendars.IS_PRIMARY
        )
        val selection = "${CalendarContract.Calendars.VISIBLE} = 1 AND " +
                "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ${CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR}"

        var fallbackId: Long? = null
        appContext.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            selection,
            null,
            null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val accountType = cursor.getString(1).orEmpty()
                val isPrimary = cursor.getInt(2) == 1
                if (accountType == "com.google" && isPrimary) return id
                if (accountType == "com.google" && fallbackId == null) fallbackId = id
                if (fallbackId == null) fallbackId = id
            }
        }
        return fallbackId
    }

    private fun eventExists(eventId: Long): Boolean {
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        val projection = arrayOf(CalendarContract.Events._ID, CalendarContract.Events.DELETED)
        appContext.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                return cursor.getInt(1) == 0
            }
        }
        return false
    }

    private fun upsertReminder(eventId: Long, leadMinutes: Int) {
        val minutes = leadMinutes.coerceAtLeast(1)
        appContext.contentResolver.delete(
            CalendarContract.Reminders.CONTENT_URI,
            "${CalendarContract.Reminders.EVENT_ID} = ?",
            arrayOf(eventId.toString())
        )
        val reminderValues = ContentValues().apply {
            put(CalendarContract.Reminders.EVENT_ID, eventId)
            put(CalendarContract.Reminders.MINUTES, minutes)
            put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
        }
        appContext.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, reminderValues)
    }

    private fun computeStartMillis(schedule: FeedingScheduleEntity): Long {
        val epochDay = schedule.startDateEpochDay ?: FeedingCalendarPlanner.today()
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * 86_400_000L
        }
        val localCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, (schedule.timeMinutes / 60) % 24)
            set(Calendar.MINUTE, schedule.timeMinutes % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return localCal.timeInMillis
    }

    private fun buildRRule(schedule: FeedingScheduleEntity): String {
        val dayCodes = mapOf(
            1 to "MO",
            2 to "TU",
            3 to "WE",
            4 to "TH",
            5 to "FR",
            6 to "SA",
            7 to "SU"
        )
        val byDay = DayOfWeekMask.toDays(schedule.daysOfWeekMask)
            .sorted()
            .mapNotNull { dayCodes[it] }
            .joinToString(",")

        val parts = mutableListOf("FREQ=WEEKLY")
        if (byDay.isNotEmpty()) parts.add("BYDAY=$byDay")

        schedule.endDateEpochDay?.let { endDay ->
            val untilFormatter = SimpleDateFormat("yyyyMMdd'T'235959'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            parts.add("UNTIL=${untilFormatter.format(Date(endDay * 86_400_000L))}")
        }
        return parts.joinToString(";")
    }

    private fun eventKey(scheduleId: Long) = "calendar_event_$scheduleId"

    companion object {
        private const val KEY_SYNC_ENABLED = "google_calendar_sync_enabled"
    }
}