package com.tecsup.petmin

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.tecsup.petmin.ui.components.PetMinWelcome
import com.tecsup.petmin.ui.theme.PetMinTheme
import org.junit.Rule
import org.junit.Test

class PetMinWelcomeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun welcomeFinishesAndDoesNotReplayAfterRecreation() {
        composeRule.mainClock.autoAdvance = false
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            PetMinTheme { PetMinWelcome { Text("Pantalla principal") } }
        }
        composeRule.onNodeWithTag("petminWelcome").assertIsDisplayed()
        composeRule.onNodeWithText("Pantalla principal").assertDoesNotExist()
        composeRule.mainClock.advanceTimeBy(3_200)
        composeRule.onNodeWithText("Pantalla principal").assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithTag("petminWelcome").assertDoesNotExist()
        composeRule.onNodeWithText("Pantalla principal").assertIsDisplayed()
    }

    @Test
    fun notificationEntrySkipsWelcome() {
        composeRule.setContent {
            PetMinTheme { PetMinWelcome(skip = true) { Text("Pantalla principal") } }
        }
        composeRule.onNodeWithTag("petminWelcome").assertDoesNotExist()
        composeRule.onNodeWithText("Pantalla principal").assertIsDisplayed()
    }

    @Test
    fun recreationDuringWaveResumesRemainingTime() {
        composeRule.mainClock.autoAdvance = false
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            PetMinTheme { PetMinWelcome { Text("Pantalla principal") } }
        }
        composeRule.mainClock.advanceTimeBy(1_400)
        restoration.emulateSavedInstanceStateRestore()
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.onNodeWithTag("petminWelcome").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(600)
        composeRule.onNodeWithText("Pantalla principal").assertIsDisplayed()
    }
}
