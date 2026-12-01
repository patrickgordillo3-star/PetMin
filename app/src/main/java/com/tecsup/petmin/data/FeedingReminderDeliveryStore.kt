package com.tecsup.petmin.data

import android.content.Context

/** Delivery markers are separate from mission progress; they never unlock a challenge. */
class FeedingReminderDeliveryStore(context: Context, accountUid: String? = com.tecsup.petmin.data.auth.AccountStorage.activeUid(context)) {
    private val preferences = context.applicationContext
        .getSharedPreferences("petmin_reminder_deliveries_${accountUid?.let(com.tecsup.petmin.data.auth.AccountStorageNames::key) ?: "signed_out"}", Context.MODE_PRIVATE)

    fun lastNotifiedAt(scheduleId: Long): Long? =
        preferences.getLong("schedule_$scheduleId", -1L).takeIf { it >= 0 }

    fun deliverOnce(scheduleId: Long, scheduledAt: Long, deliver: () -> Unit): Boolean = synchronized(lock) {
        if (lastNotifiedAt(scheduleId) == scheduledAt) return false
        deliver()
        // Called on the receiver's IO dispatcher; retain the marker across process restarts.
        preferences.edit().putLong("schedule_$scheduleId", scheduledAt).commit()
        true
    }

    private companion object { val lock = Any() }
}
