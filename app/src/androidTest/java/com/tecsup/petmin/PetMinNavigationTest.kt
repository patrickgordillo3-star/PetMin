package com.tecsup.petmin

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
        composeRule.onNodeWithText("No hay horarios configurados").assertIsDisplayed()

        composeRule.onNodeWithText("Aprender").performClick()
        composeRule.onNodeWithText("Pregunta a PetMin").assertIsDisplayed()
        composeRule.onNodeWithText("Aún no hay una conversación. Escribe una pregunta para empezar.").assertIsDisplayed()

        composeRule.onNodeWithText("Perfil").performClick()
        composeRule.onNodeWithText("Tu mascota").assertIsDisplayed()

        composeRule.onNodeWithText("Inicio").performClick()
        composeRule.onNodeWithText("Hola, familia").assertIsDisplayed()
    }
}
