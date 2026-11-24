package com.tecsup.petmin

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.tecsup.petmin.ui.components.ChildFriendlyHero
import com.tecsup.petmin.ui.theme.PetMinTheme
import com.tecsup.petmin.ui.theme.PetSky
import org.junit.Rule
import org.junit.Test

class ChildFriendlyHeroTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun narrowScreenWithLargeTextKeepsWordsAndCharacterAccessible() {
        composeRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 1.5f)) {
                PetMinTheme {
                    Box(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                        ChildFriendlyHero("¡Hola, cuidador!", "Aprendamos a cuidar a tu mascota, paso a paso.", PetSky)
                    }
                }
            }
        }
        composeRule.onNodeWithText("¡Hola, cuidador!").assertIsDisplayed()
        composeRule.onNodeWithText("Aprendamos a cuidar a tu mascota, paso a paso.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Perrito PetMin feliz").performScrollTo().assertIsDisplayed()
    }
}
