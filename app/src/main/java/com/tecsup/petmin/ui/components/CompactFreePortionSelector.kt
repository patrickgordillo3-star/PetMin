package com.tecsup.petmin.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tecsup.petmin.data.VisualPortion
import com.tecsup.petmin.ui.theme.*

@Composable
fun CompactFreePortionSelector(
    selectedLevel: Int?,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
    maxOpenMs: Int? = null
) {
    val options = VisualPortion.Preset.entries

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PetBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Porción del reto libre",
                    style = MaterialTheme.typography.labelLarge,
                    color = PetText,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    selectedLevel?.takeIf(VisualPortion::isValid)?.let { "Seleccionada: ${VisualPortion.label(it)}" } ?: "Elige al terminar",
                    style = MaterialTheme.typography.labelSmall,
                    color = PetBlue,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { preset ->
                    val level = preset.level
                    val label = preset.title
                    val isSelected = selectedLevel == level
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelect(level) },
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        label = {
                            Text(
                                label,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = PetBackground,
                            labelColor = PetText,
                            selectedContainerColor = PetBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
            PortionOpeningTime(selectedLevel, maxOpenMs)
        }
    }
}
