package com.tecsup.petmin.data

/** A late reminder must not invite an opening after the firmware's existing grace window. */
object FeedingNotificationPolicy {
    const val GRACE_MILLIS = 30_000L
    fun expiresAt(mealAt: Long): Long = mealAt + GRACE_MILLIS
    fun shouldNotify(mealAt: Long, now: Long, missionCompleted: Boolean): Boolean =
        !missionCompleted && now <= expiresAt(mealAt)
    fun tag(accountUid: String, scheduleId: Long) = "petmin-feeding:${com.tecsup.petmin.data.auth.AccountStorageNames.key(accountUid)}:$scheduleId"
    fun id(accountUid: String, scheduleId: Long, mealAt: Long): Int =
        "$accountUid:${FeedingOccurrenceEntity.idFor(scheduleId, mealAt)}".hashCode()
}
