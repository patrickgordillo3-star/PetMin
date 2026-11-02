package com.tecsup.petmin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PetMinColorScheme = lightColorScheme(
    primary = PetBlue,
    onPrimary = Color.White,
    secondary = PetCyan,
    onSecondary = PetText,
    tertiary = PetCyan,
    background = PetBackground,
    onBackground = PetText,
    surface = PetCard,
    onSurface = PetText,
    surfaceVariant = PetBackground,
    onSurfaceVariant = PetSecondaryText,
    outline = PetBorder
)

@Composable
fun PetMinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PetMinColorScheme,
        typography = Typography,
        content = content
    )
}
