package com.tecsup.petmin.ui.components

import android.os.Build
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.net.toUri
import com.tecsup.petmin.data.FeedingNotificationAccess

@Composable
fun FeedingNotificationSettings(onRequestNotifications: () -> Unit, onRefresh: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val refresh by rememberUpdatedState(onRefresh)
    var enabled by remember { mutableStateOf(FeedingNotificationAccess.notificationsEnabled(context)) }
    var precise by remember { mutableStateOf(FeedingNotificationAccess.exactAlarmsAllowed(context)) }
    var error by remember { mutableStateOf<String?>(null) }
    DisposableEffect(lifecycle, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                enabled = FeedingNotificationAccess.notificationsEnabled(context)
                precise = FeedingNotificationAccess.exactAlarmsAllowed(context)
                refresh()
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Avisos de retos", style = MaterialTheme.typography.titleMedium)
        Text(if (enabled) "Notificaciones activadas." else "Activa las notificaciones para recibir el aviso del reto.",
            style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = onRequestNotifications, modifier = Modifier.fillMaxWidth()) {
            Text(if (enabled) "Revisar notificaciones" else "Activar avisos educativos")
        }
        if (Build.VERSION.SDK_INT >= 31) {
            Text(if (precise) "Alarmas y recordatorios: precisión habilitada."
                else "Para avisarte a la hora elegida, permite «Alarmas y recordatorios» en Android. Sin ese permiso, el aviso puede retrasarse.",
                style = MaterialTheme.typography.bodySmall)
            if (!precise) OutlinedButton(onClick = {
                error = null
                runCatching { context.startActivity(FeedingNotificationAccess.alarmSettings(context)) }
                    .onFailure {
                        runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            "package:${context.packageName}".toUri())) }
                            .onFailure { error = "No se pudo abrir Ajustes. Revisa los permisos de PetMin desde Android." }
                    }
            }, modifier = Modifier.fillMaxWidth()) { Text("Mejorar precisión de los avisos") }
        }
        Text("La anticipación se elige en cada comida: 30 minutos por defecto. La apertura automática depende del horario confirmado en el ESP32.",
            style = MaterialTheme.typography.bodySmall)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}
