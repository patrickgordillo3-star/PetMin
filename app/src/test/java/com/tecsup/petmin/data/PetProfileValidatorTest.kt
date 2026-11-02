package com.tecsup.petmin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetProfileValidatorTest {
    @Test
    fun acceptsTrimmedProfileAndOptionalAge() {
        val result = PetProfileValidator.validate("  Nube  ", " gato ", "")

        assertEquals(PetProfileValidation.Valid("Nube", "gato", null), result)
    }

    @Test
    fun acceptsAgeAtBothBounds() {
        assertEquals(
            PetProfileValidation.Valid("Nube", "gato", 0),
            PetProfileValidator.validate("Nube", "gato", "0")
        )
        assertEquals(
            PetProfileValidation.Valid("Nube", "gato", 100),
            PetProfileValidator.validate("Nube", "gato", "100")
        )
    }

    @Test
    fun rejectsBlankNameOrSpecies() {
        assertEquals("Escribe el nombre de tu mascota.", invalidMessage(" ", "perro", "2"))
        assertEquals("Escribe la especie de tu mascota.", invalidMessage("Nube", " ", "2"))
    }

    @Test
    fun rejectsNonNumericAndOutOfRangeAge() {
        assertEquals("La edad debe ser un número entre 0 y 100 años.", invalidMessage("Nube", "gato", "muchos"))
        assertEquals("La edad debe ser un número entre 0 y 100 años.", invalidMessage("Nube", "gato", "-1"))
        assertEquals("La edad debe ser un número entre 0 y 100 años.", invalidMessage("Nube", "gato", "101"))
    }

    @Test
    fun rejectsOverlongFields() {
        assertTrue(PetProfileValidator.validate("n".repeat(51), "gato", "") is PetProfileValidation.Invalid)
        assertTrue(PetProfileValidator.validate("Nube", "e".repeat(31), "") is PetProfileValidation.Invalid)
    }

    private fun invalidMessage(name: String, species: String, age: String): String {
        val result = PetProfileValidator.validate(name, species, age)
        assertTrue("Expected invalid result, got $result", result is PetProfileValidation.Invalid)
        return (result as PetProfileValidation.Invalid).message
    }
}
