package com.tecsup.petmin

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test

class PetMinNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun bottomNavigationOpensAllFourScreens() {
        composeRule.onNodeWithText("Hola, familia").assertIsDisplayed()

        // Select the bottom navigation item while the home screen is still visible.
        composeRule.onAllNodesWithText("Alimentación").get(0).performClick()
        composeRule.onNodeWithText("Hoy").assertIsDisplayed()

        composeRule.onNodeWithText("Aprender").performClick()
        composeRule.onNodeWithText("Pregunta a PetMin").assertIsDisplayed()
        composeRule.onNodeWithText("Aún no hay una conversación. Escribe una pregunta para empezar.").assertIsDisplayed()

        composeRule.onNodeWithText("Perfil").performClick()
        composeRule.onNodeWithText("Tu mascota").assertIsDisplayed()

        composeRule.onNodeWithText("Inicio").performClick()
        composeRule.onNodeWithText("Hola, familia").assertIsDisplayed()
    }

    @Test
    fun feedingCalendarOpensSimpleMealPlanFlow() {
        composeRule.onAllNodesWithText("Alimentación").get(0).performClick()
        composeRule.onNodeWithTag("newFeedingFab").performScrollTo().performClick()
        composeRule.onNodeWithText("Plan de alimentación").assertIsDisplayed()
        val chooseCountIsVisible = composeRule.onAllNodesWithText("¿Cuántas comidas quieres programar al día?")
            .fetchSemanticsNodes().isNotEmpty()
        if (chooseCountIsVisible) {
            composeRule.onNodeWithText("¿Cuántas comidas quieres programar al día?").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("2 comidas").performClick()
            composeRule.onNodeWithText("Comida 1").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Comida 2").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Guardar plan").performScrollTo().assertIsDisplayed()
            composeRule.onAllNodesWithText("Opciones avanzadas").get(0).performScrollTo().performClick()
            composeRule.onAllNodesWithText("Repetir todos los días").get(0).performScrollTo().assertIsDisplayed()
        } else {
            composeRule.onNodeWithText("Tu plan actual").assertIsDisplayed()
            composeRule.onNodeWithText("Añadir otra comida").performScrollTo().performClick()
            composeRule.onNodeWithText("Guardar plan").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun feedingOpensDispenserConfigurationWithoutClaimingHardwareConnection() {
        composeRule.onAllNodesWithText("Alimentación").get(0).performClick()
        composeRule.onNodeWithText("Configurar dispensador").performScrollTo().performClick()
        composeRule.onNodeWithText("No configurado").assertIsDisplayed()

        composeRule.onNodeWithText("Buscar dispositivos").performScrollTo().performClick()
        composeRule.onNodeWithText("Error").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "La comunicación con el ESP32 aún no está disponible: falta definir el firmware, el protocolo y la autenticación."
        ).performScrollTo().assertIsDisplayed()
    }
}
