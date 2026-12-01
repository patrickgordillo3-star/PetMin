package com.tecsup.petmin.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun ChallengeAdvanceSelector(minutes: Int, onChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Abrir el reto antes de la comida", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(15, 30, 60).forEach { value ->
                FilterChip(selected = minutes == value, onClick = { onChange(value) }, label = { Text("$value min") })
            }
        }
        Slider(value = minutes.coerceIn(0, 120).toFloat(), onValueChange = { onChange(it.roundToInt()) },
            valueRange = 0f..120f, steps = 23, modifier = Modifier.fillMaxWidth().testTag("challengeAdvance"))
        Text(if (minutes == 0) "Aviso y reto a la hora de la comida." else "Aviso y reto disponibles $minutes minutos antes.",
            style = MaterialTheme.typography.bodyMedium)
        Text("Completar el reto puede abrir esta comida antes. Si no se realiza, el horario confirmado en el ESP32 actúa como respaldo sin repetir la apertura.",
            style = MaterialTheme.typography.bodySmall)
    }
}
