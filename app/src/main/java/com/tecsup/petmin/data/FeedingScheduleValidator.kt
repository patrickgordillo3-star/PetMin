package com.tecsup.petmin.data

sealed interface FeedingScheduleValidation {
    data class Valid(
        val timeMinutes: Int,
        val name: String = "Comida",
        val daysOfWeekMask: Int = DayOfWeekMask.ALL_DAYS,
        val portionLevel: Int? = null
    ) : FeedingScheduleValidation
    data class Invalid(val message: String) : FeedingScheduleValidation
}

object FeedingScheduleValidator {
    private val timePattern = Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")

    fun validate(time: String, portionLevel: Int?): FeedingScheduleValidation {
        return validate("Comida", time, DayOfWeekMask.ALL_DAYS, portionLevel)
    }

    fun validate(name: String, time: String, daysOfWeekMask: Int, portionLevel: Int? = null): FeedingScheduleValidation {
        val normalizedName = name.trim()
        if (normalizedName.isEmpty()) return FeedingScheduleValidation.Invalid("Escribe el nombre de esta comida.")
        if (normalizedName.length > 40) return FeedingScheduleValidation.Invalid("El nombre debe tener 40 caracteres o menos.")
        if (daysOfWeekMask !in 1..DayOfWeekMask.ALL_DAYS) return FeedingScheduleValidation.Invalid("Selecciona al menos un día de repetición.")
        val normalizedTime = time.trim()
        if (!timePattern.matches(normalizedTime)) {
            return FeedingScheduleValidation.Invalid("Escribe la hora en formato de 24 horas, por ejemplo 08:30.")
        }
        val (hours, minutes) = normalizedTime.split(":").map(String::toInt)
        if (portionLevel == null) return FeedingScheduleValidation.Invalid("Elige una porción visual para esta comida.")
        if (!VisualPortion.isValid(portionLevel)) return FeedingScheduleValidation.Invalid("Elige una porción visual válida.")
        return FeedingScheduleValidation.Valid(hours * 60 + minutes, normalizedName, daysOfWeekMask, portionLevel)
    }
}
