package com.tecsup.petmin.data

sealed interface FeedingScheduleValidation {
    data class Valid(val timeMinutes: Int, val amountGrams: Int) : FeedingScheduleValidation
    data class Invalid(val message: String) : FeedingScheduleValidation
}

object FeedingScheduleValidator {
    private val timePattern = Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")

    fun validate(time: String, amountGrams: String): FeedingScheduleValidation {
        val normalizedTime = time.trim()
        if (!timePattern.matches(normalizedTime)) {
            return FeedingScheduleValidation.Invalid("Escribe la hora en formato de 24 horas, por ejemplo 08:30.")
        }
        val amount = amountGrams.trim().toIntOrNull()
            ?: return FeedingScheduleValidation.Invalid("Escribe la cantidad de alimento en gramos.")
        if (amount !in 1..5000) {
            return FeedingScheduleValidation.Invalid("La cantidad debe estar entre 1 y 5000 gramos.")
        }
        val (hours, minutes) = normalizedTime.split(":").map(String::toInt)
        return FeedingScheduleValidation.Valid(hours * 60 + minutes, amount)
    }
}
