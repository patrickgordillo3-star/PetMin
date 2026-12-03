package com.tecsup.petmin.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.tecsup.petmin.data.VisualPortion

/** Shows the same calculation used by MQTT and the persisted feeding plan. */
@Composable
fun PortionOpeningTime(level: Int?, maxOpenMs: Int?) {
    if (level == null) return
    val duration = VisualPortion.openingTimeText(level, maxOpenMs)
    Text(
        text = duration?.let { "Apertura solicitada: $it" }
            ?: "Conecta el ESP32 para consultar el tiempo de apertura de esta porción.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("portionOpeningTime")
    )
}
