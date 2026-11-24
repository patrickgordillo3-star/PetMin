package com.tecsup.petmin

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.tecsup.petmin.ui.components.VisualPortionSelector
import com.tecsup.petmin.ui.theme.PetMinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.semantics.SemanticsProperties

class VisualPortionSelectorTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun presetsAndFineAdjustmentChangeTheChosenVisualPortion() {
        val level = mutableStateOf<Int?>(null)
        composeRule.setContent { PetMinTheme { VisualPortionSelector(level.value, { level.value = it }) } }
        composeRule.onNodeWithText("Elige una porción para comenzar").assertIsDisplayed()
        composeRule.onNodeWithTag("portionThumb", useUnmergedTree = true)
            .assertIsDisplayed().assertWidthIsEqualTo(30.dp).assertHeightIsEqualTo(30.dp)
        composeRule.onNodeWithTag("portionPlate").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Sin porción seleccionada"))
        val emptyPlate = composeRule.onNodeWithTag("portionPlate").captureToImage()
        composeRule.onNodeWithTag("portionPoca").performClick()
        composeRule.runOnIdle { assertEquals(25, level.value) }
        val smallPlate = composeRule.onNodeWithTag("portionPlate").captureToImage()
        composeRule.onNodeWithTag("portionMedia").performClick()
        composeRule.onNodeWithText("Porción media · ajuste fino 50").assertIsDisplayed()
        composeRule.onNodeWithTag("portionPlate").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Media · ajuste 50"))
        composeRule.onNodeWithTag("portionMucha").performClick()
        composeRule.runOnIdle { assertEquals(100, level.value) }
        val fullPlate = composeRule.onNodeWithTag("portionPlate").captureToImage()
        val fullPixels = fullPlate.toPixelMap()
        var kibblePixels = 0
        for (y in 0 until fullPlate.height) for (x in 0 until fullPlate.width) {
            val color = fullPixels[x, y]
            if (color.red > color.green * 1.15f && color.green > color.blue * 1.2f) kibblePixels++
        }
        assertTrue("El sombreado debe usar tonos marrones de croquetas", kibblePixels > fullPlate.width * fullPlate.height / 20)
        val smallShadedArea = changedPixels(emptyPlate, smallPlate)
        assertTrue("La porción poca debe sombrear el interior", smallShadedArea > 0)
        assertTrue("La porción mucha debe sombrear una superficie mayor", changedPixels(emptyPlate, fullPlate) > smallShadedArea)
        composeRule.onNodeWithTag("portionSlider").performSemanticsAction(SemanticsActions.SetProgress) { it(73f) }
        composeRule.onNodeWithText("Porción mucha · ajuste fino 73").assertIsDisplayed()
        composeRule.onNodeWithTag("portionPlate").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Mucha · ajuste 73"))
    }

    private fun changedPixels(empty: ImageBitmap, selected: ImageBitmap): Int {
        assertEquals(empty.width, selected.width)
        assertEquals(empty.height, selected.height)
        val base = empty.toPixelMap()
        val pixels = selected.toPixelMap()
        var changed = 0
        for (y in 0 until empty.height) for (x in 0 until empty.width) {
            val a = base[x, y]
            val b = pixels[x, y]
            if (abs(a.red - b.red) + abs(a.green - b.green) + abs(a.blue - b.blue) > .08f) changed++
        }
        return changed
    }
}
