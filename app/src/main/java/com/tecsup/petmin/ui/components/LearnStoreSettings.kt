package com.tecsup.petmin.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.tecsup.petmin.BuildConfig
import com.tecsup.petmin.data.learn.LearnBankPackage
import com.tecsup.petmin.data.learn.LearnBankSelection
import com.tecsup.petmin.data.learn.LearnStoreConfig
import com.tecsup.petmin.data.learn.LearnStoreRepository
import kotlinx.coroutines.launch

@Composable
fun LearnStoreSettings(repository: LearnStoreRepository) {
    val context = LocalContext.current.applicationContext
    val browser = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()
    val auth = remember { FirebaseAuth.getInstance() }
    var user by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { user = it.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    var connectionOpen by remember { mutableStateOf(false) }
    var banksOpen by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf(LearnStoreConfig.baseUrl(context)) }
    var connectionError by remember { mutableStateOf<String?>(null) }
    var development by remember { mutableStateOf(false) }
    var packages by remember { mutableStateOf<List<LearnBankPackage>>(emptyList()) }
    var selectedIds by remember(user?.uid) {
        mutableStateOf(LearnBankSelection.selectedPackageIds(context).orEmpty())
    }
    var loading by remember { mutableStateOf(false) }
    var packagesError by remember { mutableStateOf<String?>(null) }
    val availableIds = remember(packages) { packages.map(LearnBankPackage::id).toSet() }

    fun refreshPackages() {
        if (user == null) {
            packagesError = "Inicia sesión en PetMin con el mismo correo que usas en la tienda."
            return
        }
        coroutineScope.launch {
            loading = true
            packagesError = null
            try {
                val result = repository.purchasedPackages()
                packages = result
                selectedIds = LearnBankSelection.reconcile(context, result.map(LearnBankPackage::id).toSet())
            } catch (error: Exception) {
                packagesError = error.message ?: "No se pudieron actualizar tus bancos. Inténtalo otra vez."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(banksOpen, user?.uid) {
        if (banksOpen) refreshPackages()
    }

    OutlinedButton(
        onClick = { address = LearnStoreConfig.baseUrl(context); connectionError = null; connectionOpen = true },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) { Text("Conectar con PetMin Learn") }
    OutlinedButton(
        onClick = { packagesError = null; banksOpen = true },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) { Text("Seleccionar bancos de preguntas") }

    if (connectionOpen) AlertDialog(
        onDismissRequest = { connectionOpen = false },
        title = { Text("PetMin Learn") },
        text = {
            Column(
                Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Compra temas en la tienda con tu cuenta de PetMin. Cuando la compra esté aprobada, actualiza tus bancos aquí para usarlos en los retos.")
                OutlinedTextField(
                    address,
                    { address = it; connectionError = null },
                    label = { Text("Servidor PetMin Learn") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { address = LearnStoreConfig.SERVER; connectionError = null }) {
                    Text("Usar servidor en Internet")
                }
                if (BuildConfig.DEBUG) {
                    TextButton(onClick = { development = !development }) {
                        Text(if (development) "Ocultar opciones de desarrollo" else "Opciones de desarrollo")
                    }
                    if (development) {
                        TextButton(onClick = { address = LearnStoreConfig.EMULATOR; connectionError = null }) { Text("Usar emulador local") }
                        TextButton(onClick = { address = LearnStoreConfig.USB; connectionError = null }) { Text("Usar teléfono por USB") }
                        Text("USB requiere preparar el túnel en la computadora. Estas opciones solo sirven durante el desarrollo local.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                connectionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                try { LearnStoreConfig.save(context, address); connectionOpen = false }
                catch (error: IllegalArgumentException) { connectionError = error.message }
            }) { Text("Guardar") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { connectionOpen = false }) { Text("Cancelar") }
                TextButton(onClick = {
                    try {
                        LearnStoreConfig.save(context, address)
                        browser.openUri(LearnStoreConfig.baseUrl(context) + "/tienda")
                        connectionOpen = false
                    } catch (_: Exception) {
                        connectionError = "No se pudo abrir la tienda. Revisa la dirección y el navegador."
                    }
                }) { Text("Abrir tienda") }
            }
        }
    )

    if (banksOpen) AlertDialog(
        onDismissRequest = { banksOpen = false },
        title = { Text("Mis bancos de preguntas") },
        text = {
            Column(
                Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Los temas marcados se usarán en tus próximos retos. Se sincronizan con las compras aprobadas de la cuenta conectada.", style = MaterialTheme.typography.bodySmall)
                if (loading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Buscando tus compras…", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (!loading && packages.isEmpty() && packagesError == null) {
                    Text("Aún no hay temas comprados y aprobados para esta cuenta. Después de comprar en la tienda, vuelve aquí y actualiza la lista.", style = MaterialTheme.typography.bodySmall)
                }
                packages.forEach { bank ->
                    val checked = bank.id in selectedIds
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { shouldSelect ->
                            val updated = if (shouldSelect) selectedIds + bank.id else selectedIds - bank.id
                            LearnBankSelection.save(context, updated, availableIds)
                            selectedIds = updated
                        })
                        Column(
                            modifier = Modifier.weight(1f).clickable {
                                val updated = if (checked) selectedIds - bank.id else selectedIds + bank.id
                                LearnBankSelection.save(context, updated, availableIds)
                                selectedIds = updated
                            },
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(bank.topic ?: bank.name, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                listOfNotNull(bank.course, "${bank.questionCount} preguntas").joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider()
                }
                packagesError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = { refreshPackages() }, enabled = !loading) { Text("Actualizar compras") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { runCatching { browser.openUri(LearnStoreConfig.baseUrl(context) + "/tienda") } }) { Text("Abrir tienda") }
                TextButton(onClick = { banksOpen = false }) { Text("Listo") }
            }
        }
    )
}
