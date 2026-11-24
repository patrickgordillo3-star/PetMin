package com.tecsup.petmin.data

sealed interface FeedingScheduleValidation {
    data class Valid(
        val timeMinutes: Int,
        val amountGrams: Int?,
        val name: String = "Comida",
        val daysOfWeekMask: Int = DayOfWeekMask.ALL_DAYS,
        val portionLevel: Int? = null
    ) : FeedingScheduleValidation
    data class Invalid(val message: String) : FeedingScheduleValidation
}

object FeedingScheduleValidator {
    private val timePattern = Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")

    fun validate(time: String, amountGrams: String): FeedingScheduleValidation {
        return validate("Comida", time, amountGrams, DayOfWeekMask.ALL_DAYS)
    }

    fun validate(name: String, time: String, amountGrams: String, daysOfWeekMask: Int, portionLevel: Int? = null): FeedingScheduleValidation {
        val normalizedName = name.trim()
        if (normalizedName.isEmpty()) return FeedingScheduleValidation.Invalid("Escribe el nombre de esta comida.")
        if (normalizedName.length > 40) return FeedingScheduleValidation.Invalid("El nombre debe tener 40 caracteres o menos.")
        if (daysOfWeekMask !in 1..DayOfWeekMask.ALL_DAYS) return FeedingScheduleValidation.Invalid("Selecciona al menos un día de repetición.")
        val normalizedTime = time.trim()
        if (!timePattern.matches(normalizedTime)) {
            return FeedingScheduleValidation.Invalid("Escribe la hora en formato de 24 horas, por ejemplo 08:30.")
        }
        val (hours, minutes) = normalizedTime.split(":").map(String::toInt)
        if (portionLevel != null) {
            if (!VisualPortion.isValid(portionLevel)) return FeedingScheduleValidation.Invalid("Elige una porción visual válida.")
            return FeedingScheduleValidation.Valid(hours * 60 + minutes, null, normalizedName, daysOfWeekMask, portionLevel)
        }
        if (amountGrams.isBlank()) return FeedingScheduleValidation.Invalid("Elige una porción visual para esta comida.")
        val amount = amountGrams.trim().toIntOrNull()
            ?: return FeedingScheduleValidation.Invalid("Escribe la cantidad de alimento en gramos.")
        if (amount !in 1..5000) {
            return FeedingScheduleValidation.Invalid("La cantidad debe estar entre 1 y 5000 gramos.")
        }
        return FeedingScheduleValidation.Valid(hours * 60 + minutes, amount, normalizedName, daysOfWeekMask)
    }
}
