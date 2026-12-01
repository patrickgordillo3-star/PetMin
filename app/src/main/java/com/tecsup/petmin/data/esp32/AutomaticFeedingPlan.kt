package com.tecsup.petmin.data.esp32

import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.VisualPortion
import java.security.MessageDigest
import java.util.TimeZone

data class AutomaticFeedingRule(
    val id: Long, val minute: Int, val days: Int, val firstDay: Long, val lastDay: Long, val durationMs: Int,
    val leadMinutes: Int = 30
)

data class AutomaticFeedingPlan(val offsetSeconds: Int, val rules: List<AutomaticFeedingRule>) {
    val version: String get() = MessageDigest.getInstance("SHA-256").digest(
        ("$offsetSeconds|" + rules.joinToString(";") { "${it.id},${it.minute},${it.days},${it.firstDay},${it.lastDay},${it.durationMs},${it.leadMinutes}" })
            .toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 255) }

    companion object {
        fun from(schedules: List<FeedingScheduleEntity>, maxOpenMs: Int, zone: TimeZone = TimeZone.getDefault()): AutomaticFeedingPlan {
            val active = schedules.filter { it.isActive }.sortedBy { it.id }
            if (active.isEmpty()) return AutomaticFeedingPlan(0, emptyList())
            require(!zone.useDaylightTime()) { "La programación autónoma requiere una zona sin cambios de horario estacional, como Lima." }
            require(active.size <= 16) { "El ESP32 admite hasta 16 comidas activas. No se envió un plan parcial." }
            val rules = active.map { schedule ->
                require(schedule.id > 0 && schedule.timeMinutes in 0..1439 && schedule.daysOfWeekMask in 1..127) { "Hay una rutina inválida; revisa sus días y hora." }
                val level = schedule.portionLevel
                require(schedule.notificationLeadMinutes in 0..1440) { "Revisa la anticipación del reto." }
                require(level != null && VisualPortion.isValid(level) && schedule.amountGrams == null) { "Elige una porción visual en cada comida activa antes de programar el ESP32." }
                val first = schedule.startDateEpochDay ?: 0L
                val last = if (schedule.isOneTime) {
                    require(schedule.startDateEpochDay != null) { "La comida única necesita una fecha." }
                    first
                } else schedule.endDateEpochDay ?: 100_000L
                require(first in 0..100_000 && last in first..100_000) { "Revisa las fechas de las comidas." }
                AutomaticFeedingRule(schedule.id, schedule.timeMinutes,
                    if (schedule.isOneTime) 1 shl ((first + 3) % 7).toInt() else schedule.daysOfWeekMask, first, last,
                    VisualPortion.durationMillis(level, maxOpenMs), schedule.notificationLeadMinutes)
            }
            for (i in rules.indices) for (j in 0 until i) {
                val a = rules[i]; val b = rules[j]
                val start = maxOf(a.firstDay, b.firstDay); val end = minOf(a.lastDay, b.lastDay)
                val overlap = a.minute == b.minute && start <= end &&
                    (start..minOf(end, start + 6)).any { day ->
                        val bit = 1 shl ((day + 3) % 7).toInt()
                        a.days and b.days and bit != 0
                    }
                require(!overlap) { "Hay comidas que coinciden a la misma hora. Sepáralas para programar el dispensador." }
            }
            return AutomaticFeedingPlan(zone.rawOffset / 1000, rules)
        }
    }
}
