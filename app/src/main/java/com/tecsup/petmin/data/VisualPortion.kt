package com.tecsup.petmin.data

/** Relative opening-time setting, never a weight or a claim of food delivered. */
object VisualPortion {
    enum class Preset(val level: Int, val title: String) {
        SMALL(25, "Poca"), MEDIUM(50, "Media"), LARGE(100, "Mucha")
    }
    const val MIN = 1
    const val MAX = 100
    fun isValid(level: Int) = level in MIN..MAX

    fun label(level: Int): String = when (level) {
        in 1..33 -> "Poca"
        in 34..66 -> "Media"
        in 67..100 -> "Mucha"
        else -> "Sin ajustar"
    }

    fun description(level: Int?): String = when {
        level != null && isValid(level) -> "Porción ${label(level).lowercase()} · ajuste $level"
        else -> "Porción sin ajustar"
    }

    fun durationMillis(level: Int, deviceMaxOpenMs: Int): Int {
        require(isValid(level)) { "Elige una porción visual válida." }
        require(deviceMaxOpenMs in 1..3_000) { "El ESP32 no confirmó un límite compatible de apertura." }
        return ((deviceMaxOpenMs.toLong() * level) / MAX).toInt().coerceAtLeast(1)
    }

    fun openingTimeText(level: Int?, deviceMaxOpenMs: Int?): String? {
        if (level == null || !isValid(level) || deviceMaxOpenMs == null || deviceMaxOpenMs !in 1..3_000) return null
        val seconds = durationMillis(level, deviceMaxOpenMs).toBigDecimal().movePointLeft(3)
        return seconds.stripTrailingZeros().toPlainString().replace('.', ',') + " s"
    }
}
