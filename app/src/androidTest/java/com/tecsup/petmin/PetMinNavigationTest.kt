package com.tecsup.petmin

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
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
        composeRule.onNodeWithText("Rutinas de alimentación").assertIsDisplayed()

        composeRule.onNodeWithText("Aprender").performClick()
        composeRule.onNodeWithText("Pregunta a PetMin").assertIsDisplayed()
        composeRule.onNodeWithText("Aún no hay una conversación. Escribe una pregunta para empezar.").assertIsDisplayed()

        composeRule.onNodeWithText("Perfil").performClick()
        composeRule.onNodeWithText("Tu mascota").assertIsDisplayed()

        composeRule.onNodeWithText("Inicio").performClick()
        composeRule.onNodeWithText("Hola, familia").assertIsDisplayed()
    }

    @Test
    fun feedingOpensDispenserConfigurationWithoutClaimingHardwareConnection() {
        composeRule.onAllNodesWithText("Alimentación").get(0).performClick()
        composeRule.onNodeWithText("Configurar dispensador").performClick()
        composeRule.onNodeWithText("No configurado").assertIsDisplayed()

        composeRule.onNodeWithText("Buscar dispositivos").performScrollTo().performClick()
        composeRule.onNodeWithText("Error").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "La comunicación con el ESP32 aún no está disponible: falta definir el firmware, el protocolo y la autenticación."
        ).performScrollTo().assertIsDisplayed()
    }
}
