package com.tecsup.petmin.ui.theme

import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PetMinColorScheme = lightColorScheme(
    primary = PetBlue,
    onPrimary = Color.White,
    primaryContainer = PetSky,
    onPrimaryContainer = PetText,
    secondaryContainer = PetMint,
    onSecondaryContainer = PetText,
    tertiaryContainer = PetLilac,
    onTertiaryContainer = PetText,
    secondary = PetCyan,
    onSecondary = PetText,
    tertiary = PetCyan,
    background = PetBackground,
    onBackground = PetText,
    surface = PetCard,
    onSurface = PetText,
    surfaceTint = PetBlue,
    surfaceContainer = PetCard,
    surfaceContainerLow = PetBackground,
    surfaceContainerHigh = PetSky,
    surfaceContainerHighest = PetSky,
    surfaceVariant = PetBackground,
    onSurfaceVariant = PetSecondaryText,
    outline = PetBorder,
    outlineVariant = PetBorder
)

@Composable
fun PetMinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PetMinColorScheme,
        typography = Typography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(26.dp),
            extraLarge = RoundedCornerShape(32.dp)
        ),
        content = content
    )
}
