package com.tecsup.petmin.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tecsup.petmin.viewmodel.MqttViewModel

@Composable
fun DispenserTestPanel(monitor: MqttViewModel, mealBusy: Boolean, onConfirmOpen: () -> Unit) {
    val state by monitor.state.collectAsStateWithLifecycle()
    val controls by monitor.controls.collectAsStateWithLifecycle()
    var confirmOpen by remember { mutableStateOf(false) }
    val enabled = state.canControl(System.currentTimeMillis()) && !controls.busy && !mealBusy

    Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Prueba del dispensador", style = MaterialTheme.typography.titleMedium)
            Text("Abre la compuerta para comprobar el mecanismo. Esta prueba puede liberar alimento y no se registra como una comida entregada.",
                style = MaterialTheme.typography.bodyMedium)
            Button(onClick = { confirmOpen = true }, enabled = enabled,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("testDispenserOpen")) {
                Text(if (controls.testInProgress) "Prueba en curso…" else "Abrir dispensador (prueba)")
            }
            if (controls.testInProgress) LinearProgressIndicator(Modifier.fillMaxWidth())
            controls.testNotice?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (!enabled && !controls.testInProgress) Text(
                if (mealBusy) "Espera a que termine la misión actual."
                else "Requiere conexión MQTT y confirmación reciente del ESP32 con servo habilitado.",
                style = MaterialTheme.typography.bodySmall)
        }
    }
    if (confirmOpen) AlertDialog(
        onDismissRequest = { confirmOpen = false },
        title = { Text("Confirmar apertura de prueba") },
        text = { Text("Una persona adulta debe comprobar que el mecanismo esté libre. Se enviará una apertura; el firmware está configurado para cerrar a los 3 segundos.") },
        confirmButton = {
            TextButton(enabled = enabled, onClick = { confirmOpen = false; onConfirmOpen() }) { Text("Confirmar prueba") }
        },
        dismissButton = { TextButton(onClick = { confirmOpen = false }) { Text("Cancelar") } }
    )
}
