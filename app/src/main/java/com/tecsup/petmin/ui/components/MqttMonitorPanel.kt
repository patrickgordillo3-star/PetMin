package com.tecsup.petmin.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tecsup.petmin.viewmodel.MqttViewModel

@Composable
fun MqttMonitorPanel(monitor: MqttViewModel) {
    val state by monitor.state.collectAsStateWithLifecycle()
    val controls by monitor.controls.collectAsStateWithLifecycle()
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Estado MQTT del ESP32", style = MaterialTheme.typography.titleMedium)
            Text(when {
                state.brokerConnected -> "Broker: conectado"
                state.sessionStarted -> "Broker: reconectando…"
                else -> "Broker: desconectado"
            })
            Text("Disponibilidad: ${state.availability}")
            Text("Señal Wi-Fi: " + (state.wifiRssi?.let { "$it dBm" } ?: "Sin datos"))
            Text("Tiempo encendido: " + (state.uptimeSeconds?.let { "$it segundos" } ?: "Sin datos"))
            Text("Última telemetría: " + (state.lastReceivedAt?.let {
                java.text.DateFormat.getTimeInstance().format(java.util.Date(it))
            } ?: "Sin confirmación reciente"))
            if (state.lastReceivedAt != null) {
                Text("Apertura por reto: " + if (state.supportsChallengeFeeding) "compatible" else "sin soporte confirmado")
                if (!state.supportsChallengeFeeding) {
                    Text("Carga el firmware actualizado en el ESP32 y espera su nueva telemetría. Después confirma el plan en Comidas.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            if (!state.sessionStarted) {
                Text("Usuario MQTT: petmin-app-test-001", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = password, onValueChange = { password = it },
                    label = { Text("Contraseña MQTT de Android") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false
                    ),
                    trailingIcon = {
                        TextButton(enabled = !controls.busy, onClick = { showPassword = !showPassword }) {
                            Text(if (showPassword) "Ocultar" else "Mostrar")
                        }
                    },
                    singleLine = true,
                    enabled = !controls.busy, modifier = Modifier.fillMaxWidth())
                Button(enabled = !controls.busy && password.isNotBlank(), onClick = {
                    monitor.connect(password)
                    password = ""
                    showPassword = false
                }) { Text(if (controls.busy) "Conectando…" else "Conectar MQTT") }
                TextButton(enabled = !controls.busy, onClick = {
                    password = ""
                    showPassword = false
                    monitor.disconnect()
                }) { Text("Olvidar credencial MQTT guardada") }
            } else {
                OutlinedButton(enabled = !controls.busy, onClick = monitor::disconnect) { Text("Desconectar") }
            }
            if (controls.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            controls.notice?.takeIf { it != state.error }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}
