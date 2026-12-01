package com.tecsup.petmin

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.platform.app.InstrumentationRegistry
import android.graphics.Bitmap
import java.io.File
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
        composeRule.mainClock.advanceTimeBy(2_500)
        val capture = composeRule.onRoot().captureToImage().asAndroidBitmap()
        val captures = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "validation")
        captures.mkdirs()
        File(captures, "welcome-natural.png").outputStream().use {
            check(capture.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        composeRule.mainClock.advanceTimeBy(4_500)
        composeRule.onNodeWithTag("petminWelcome").assertIsDisplayed()
        composeRule.onNodeWithText("Pantalla principal").assertDoesNotExist()
        composeRule.mainClock.advanceTimeBy(1_200)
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
        composeRule.mainClock.advanceTimeBy(3_000)
        restoration.emulateSavedInstanceStateRestore()
        composeRule.mainClock.advanceTimeBy(4_500)
        composeRule.onNodeWithTag("petminWelcome").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(700)
        composeRule.onNodeWithText("Pantalla principal").assertIsDisplayed()
    }
}
