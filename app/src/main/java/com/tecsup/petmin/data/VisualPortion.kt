package com.tecsup.petmin.data

/** Relative opening-time setting, never a weight or a claim of food delivered. */
object VisualPortion {
    const val MIN = 1
    const val MAX = 100
    fun isValid(level: Int) = level in MIN..MAX

    fun label(level: Int): String = when (level) {
        in 1..33 -> "Poca"
        in 34..66 -> "Media"
        in 67..100 -> "Mucha"
        else -> "Sin ajustar"
    }

    fun description(grams: Int?, level: Int?): String = when {
        level != null -> "Porción ${label(level).lowercase()} · ajuste $level"
        grams != null -> "$grams g · registro anterior"
        else -> "Porción sin ajustar"
    }

    fun durationMillis(level: Int, deviceMaxOpenMs: Int): Int {
        require(isValid(level)) { "Elige una porción visual válida." }
        require(deviceMaxOpenMs in 1..3_000) { "El ESP32 no confirmó un límite compatible de apertura." }
        return ((deviceMaxOpenMs.toLong() * level) / MAX).toInt().coerceAtLeast(1)
    }
}
