package com.tecsup.petmin.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tecsup.petmin.data.auth.AuthMode
import com.tecsup.petmin.ui.components.PetMinLogo
import com.tecsup.petmin.ui.theme.*
import com.tecsup.petmin.viewmodel.AuthUiState

@Composable
fun AuthenticationScreen(
    state: AuthUiState,
    onEmail: (String) -> Unit,
    onPassword: (String) -> Unit,
    onConfirmation: (String) -> Unit,
    onMode: (AuthMode) -> Unit,
    onSubmit: () -> Unit
) {
    var showPassword by remember { mutableStateOf(false) }
    LaunchedEffect(state.mode) { showPassword = false }
    val registering = state.mode == AuthMode.CREATE_ACCOUNT
    val resetting = state.mode == AuthMode.RESET_PASSWORD
    val title = when (state.mode) {
        AuthMode.SIGN_IN -> "¡Qué bueno verte!"
        AuthMode.CREATE_ACCOUNT -> "Creemos tu cuenta"
        AuthMode.RESET_PASSWORD -> "Recupera tu acceso"
    }
    Column(Modifier.fillMaxSize().background(PetBackground).safeDrawingPadding().imePadding()
        .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        PetMinLogo(Modifier.widthIn(max = 280.dp).fillMaxWidth().height(90.dp), horizontal = true)
        Surface(shape = RoundedCornerShape(28.dp), color = PetSky, modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = PetText, textAlign = TextAlign.Center)
                Text("Aprender y cuidar, en familia", style = MaterialTheme.typography.titleMedium, color = PetSecondaryText)
                Text("Una persona adulta crea y administra la cuenta.", color = PetSecondaryText, textAlign = TextAlign.Center)
            }
        }
        Card(Modifier.widthIn(max = 480.dp).fillMaxWidth(), shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = PetCard)) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(when { registering -> "Crear cuenta"; resetting -> "Recuperar contraseña"; else -> "Iniciar sesión" },
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = PetText)
                if (!state.configured) {
                    Text("El servicio de cuentas aún no está conectado. Falta configurar Firebase para PetMin.",
                        color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("authNotConfigured"))
                }
                OutlinedTextField(state.email, onEmail, modifier = Modifier.fillMaxWidth().testTag("authEmail"),
                    enabled = !state.busy, singleLine = true, label = { Text("Correo de la persona adulta") },
                    leadingIcon = { Icon(Icons.Default.Email, null) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                if (!resetting) {
                    OutlinedTextField(state.password, onPassword, modifier = Modifier.fillMaxWidth().testTag("authPassword"),
                        enabled = !state.busy, singleLine = true, label = { Text("Contraseña") },
                        leadingIcon = { Icon(Icons.Default.Lock, null) },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = { IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                if (showPassword) "Ocultar contraseña" else "Mostrar contraseña")
                        } })
                }
                if (registering) {
                    OutlinedTextField(state.confirmation, onConfirmation, modifier = Modifier.fillMaxWidth().testTag("authConfirmation"),
                        enabled = !state.busy, singleLine = true, label = { Text("Repite la contraseña") },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                    Text("Usa al menos 8 caracteres. Los perfiles y horarios se guardan en este teléfono; iniciar sesión no los sincroniza con otros equipos.",
                        style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
                }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("authError")) }
                state.notice?.let { Text(it, color = PetBlue, modifier = Modifier.testTag("authNotice")) }
                Button(onClick = onSubmit, enabled = !state.busy && state.configured,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("authSubmit")) {
                    if (state.busy) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(when { state.busy -> "Un momento…"; registering -> "Crear mi cuenta"; resetting -> "Enviar enlace"; else -> "Entrar" })
                }
                if (!resetting) TextButton(onClick = { onMode(if (registering) AuthMode.SIGN_IN else AuthMode.CREATE_ACCOUNT) },
                    enabled = !state.busy, modifier = Modifier.fillMaxWidth().testTag("authSwitchMode")) {
                    Text(if (registering) "Ya tengo cuenta · Iniciar sesión" else "Soy nuevo · Crear cuenta")
                }
                TextButton(onClick = { onMode(if (resetting) AuthMode.SIGN_IN else AuthMode.RESET_PASSWORD) },
                    enabled = !state.busy, modifier = Modifier.fillMaxWidth().testTag("authResetPassword")) {
                    Text(if (resetting) "Volver a iniciar sesión" else "Olvidé mi contraseña")
                }
            }
        }
        Text("La primera cuenta que entre conservará los datos que ya existan en esta instalación.",
            modifier = Modifier.widthIn(max = 440.dp), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
    }
}
