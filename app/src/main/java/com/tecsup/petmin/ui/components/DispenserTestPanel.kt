package com.tecsup.petmin.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tecsup.petmin.viewmodel.MqttViewModel

@Composable
fun DispenserTestPanel(monitor: MqttViewModel, mealBusy: Boolean, onConfirmOpen: (Int) -> Unit) {
    val state by monitor.state.collectAsStateWithLifecycle()
    val controls by monitor.controls.collectAsStateWithLifecycle()
    var confirmOpen by remember { mutableStateOf(false) }
    var portionLevel by rememberSaveable { mutableStateOf<Int?>(null) }
    val enabled = portionLevel != null && state.canControlPortion(System.currentTimeMillis()) && !controls.busy && !mealBusy

    Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Ajustar la porción a ojo", style = MaterialTheme.typography.titleMedium)
            VisualPortionSelector(portionLevel, { portionLevel = it }, enabled = !controls.busy && !mealBusy)
            Text("Observa la salida para ajustar las porciones de tus rutinas. Esta prueba puede liberar alimento y no se registra como una comida medida.",
                style = MaterialTheme.typography.bodyMedium)
            Button(onClick = { confirmOpen = true }, enabled = enabled,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("testDispenserOpen")) {
                Text(if (controls.testInProgress) "Prueba en curso…" else "Abrir dispensador (prueba)")
            }
            if (controls.testInProgress) LinearProgressIndicator(Modifier.fillMaxWidth())
            controls.testNotice?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (!enabled && !controls.testInProgress) Text(
                if (mealBusy) "Espera a que termine la misión actual."
                else if (portionLevel == null) "Elige la porción que deseas probar."
                else "Requiere conexión MQTT y telemetría reciente de un ESP32 con firmware para porciones visuales.",
                style = MaterialTheme.typography.bodySmall)
        }
    }
    if (confirmOpen) AlertDialog(
        onDismissRequest = { confirmOpen = false },
        title = { Text("Confirmar apertura de prueba") },
        text = { Text("Una persona adulta debe comprobar que el mecanismo esté libre y observar el plato. Se solicitará la porción visual elegida, con cierre automático limitado por el ESP32. No es una medida de alimento.") },
        confirmButton = {
            TextButton(enabled = enabled, onClick = { portionLevel?.let { confirmOpen = false; onConfirmOpen(it) } }) { Text("Confirmar prueba") }
        },
        dismissButton = { TextButton(onClick = { confirmOpen = false }) { Text("Cancelar") } }
    )
}
