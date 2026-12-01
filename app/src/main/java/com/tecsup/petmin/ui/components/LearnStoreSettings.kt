package com.tecsup.petmin.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.tecsup.petmin.data.learn.LearnStoreConfig
import com.tecsup.petmin.BuildConfig

@Composable
fun LearnStoreSettings() {
    val context = LocalContext.current.applicationContext
    val browser = LocalUriHandler.current
    var open by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf(LearnStoreConfig.baseUrl(context)) }
    var error by remember { mutableStateOf<String?>(null) }
    var development by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { address = LearnStoreConfig.baseUrl(context); error = null; open = true },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Conectar con PetMin Learn") }
    if (open) AlertDialog(onDismissRequest = { open = false }, title = { Text("PetMin Learn") }, text = {
        Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("El juego usa los paquetes habilitados para tu cuenta. En la tienda, una persona adulta debe entrar con el mismo correo. El checkout de esta versión es simulado y no cobra dinero.")
            OutlinedTextField(address, { address = it; error = null }, label = { Text("Servidor PetMin Learn") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = { address = LearnStoreConfig.SERVER; error = null }) { Text("Usar servidor en Internet") }
            Text("El servidor en Internet funciona con Wi-Fi o datos móviles, sin conectar el teléfono a una computadora. Usa únicamente el servidor de tu proyecto: se enviará una credencial temporal para comprobar tus paquetes.", style = MaterialTheme.typography.bodySmall)
            if (BuildConfig.DEBUG) {
                TextButton(onClick = { development = !development }) { Text(if (development) "Ocultar opciones de desarrollo" else "Opciones de desarrollo") }
                if (development) {
                    TextButton(onClick = { address = LearnStoreConfig.EMULATOR; error = null }) { Text("Usar emulador local") }
                    TextButton(onClick = { address = LearnStoreConfig.USB; error = null }) { Text("Usar teléfono por USB") }
                    Text("USB requiere preparar el túnel en la computadora. Estas opciones solo sirven durante el desarrollo local.", style = MaterialTheme.typography.bodySmall)
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }, confirmButton = { TextButton(onClick = {
        try { LearnStoreConfig.save(context, address); open = false } catch (e: IllegalArgumentException) { error = e.message }
    }) { Text("Guardar") } }, dismissButton = {
        Row {
            TextButton(onClick = { open = false }) { Text("Cancelar") }
            TextButton(onClick = {
                try { LearnStoreConfig.save(context, address); browser.openUri(LearnStoreConfig.baseUrl(context) + "/tienda"); open = false }
                catch (_: Exception) { error = "No se pudo abrir la tienda. Revisa la dirección y el navegador." }
            }) { Text("Abrir tienda de prueba") }
        }
    })
}
