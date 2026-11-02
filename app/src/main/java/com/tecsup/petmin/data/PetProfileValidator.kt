package com.tecsup.petmin.data

sealed interface PetProfileValidation {
    data class Valid(val name: String, val species: String, val ageYears: Int?) : PetProfileValidation
    data class Invalid(val message: String) : PetProfileValidation
}

object PetProfileValidator {
    fun validate(name: String, species: String, age: String): PetProfileValidation {
        val normalizedName = name.trim()
        val normalizedSpecies = species.trim()
        if (normalizedName.isEmpty()) return PetProfileValidation.Invalid("Escribe el nombre de tu mascota.")
        if (normalizedName.length > 50) return PetProfileValidation.Invalid("El nombre debe tener 50 caracteres o menos.")
        if (normalizedSpecies.isEmpty()) return PetProfileValidation.Invalid("Escribe la especie de tu mascota.")
        if (normalizedSpecies.length > 30) return PetProfileValidation.Invalid("La especie debe tener 30 caracteres o menos.")

        val normalizedAge = age.trim()
        val ageYears = if (normalizedAge.isEmpty()) {
            null
        } else {
            normalizedAge.toIntOrNull()?.takeIf { it in 0..100 }
                ?: return PetProfileValidation.Invalid("La edad debe ser un número entre 0 y 100 años.")
        }
        return PetProfileValidation.Valid(normalizedName, normalizedSpecies, ageYears)
    }
}
