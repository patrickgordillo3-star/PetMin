package com.tecsup.petmin.data.dispenser

sealed interface DispenserConfigValidation {
    data class Valid(val deviceName: String, val hostAddress: String) : DispenserConfigValidation
    data class Invalid(val message: String) : DispenserConfigValidation
}

object DispenserConfigValidator {
    fun validate(deviceName: String, hostAddress: String): DispenserConfigValidation {
        val normalizedName = deviceName.trim()
        val normalizedAddress = hostAddress.trim()
        if (normalizedName.isEmpty()) return DispenserConfigValidation.Invalid("Escribe un nombre para identificar el dispositivo.")
        if (normalizedName.length > 50) return DispenserConfigValidation.Invalid("El nombre debe tener 50 caracteres o menos.")
        if (normalizedAddress.isEmpty()) return DispenserConfigValidation.Invalid("Escribe la dirección local del dispositivo.")
        if (normalizedAddress.length > 253 || normalizedAddress.any { it.isWhitespace() } ||
            normalizedAddress.contains("://") || normalizedAddress.contains('/') || normalizedAddress.contains('?') || normalizedAddress.contains('#')
        ) {
            return DispenserConfigValidation.Invalid("Escribe una dirección local sin protocolo ni ruta.")
        }
        return DispenserConfigValidation.Valid(normalizedName, normalizedAddress)
    }
}
