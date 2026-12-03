package com.tecsup.petmin

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.tecsup.petmin.ui.components.CompactFreePortionSelector
import com.tecsup.petmin.ui.theme.PetMinTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CompactFreePortionSelectorTest {
    @get:Rule val compose = createComposeRule()

    @Test fun actualGameButtonsSendTheFullVisualLevelsAndShowTheirOpeningTimes() {
        val selected = mutableStateOf<Int?>(null)
        compose.setContent {
            PetMinTheme {
                CompactFreePortionSelector(selected.value, true, { selected.value = it }, maxOpenMs = 3000)
            }
        }
        listOf(Triple("Poca", 25, "0,75"), Triple("Media", 50, "1,5"), Triple("Mucha", 100, "3")).forEach { (label, level, seconds) ->
            compose.onNodeWithText(label).performClick()
            compose.runOnIdle { assertEquals(level, selected.value) }
            compose.onNodeWithText("Apertura solicitada: $seconds s").assertIsDisplayed()
        }
    }

    @Test fun unknownOrChangedFirmwareLimitDoesNotDisplayAnInventedDuration() {
        val maximum = mutableStateOf<Int?>(null)
        compose.setContent {
            PetMinTheme { CompactFreePortionSelector(25, true, {}, maxOpenMs = maximum.value) }
        }
        compose.onNodeWithText("Conecta el ESP32 para consultar el tiempo de apertura de esta porción.").assertIsDisplayed()
        compose.runOnIdle { maximum.value = 1000 }
        compose.onNodeWithText("Apertura solicitada: 0,25 s").assertIsDisplayed()
        compose.runOnIdle { maximum.value = 3000 }
        compose.onNodeWithText("Apertura solicitada: 0,75 s").assertIsDisplayed()
    }
}
