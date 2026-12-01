package com.tecsup.petmin.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tecsup.petmin.data.auth.*
import com.tecsup.petmin.ui.theme.PetBackground
import com.tecsup.petmin.viewmodel.AuthViewModel

@Composable
fun AuthenticationGate(content: @Composable (AccountUser, () -> Unit) -> Unit) {
    val context = LocalContext.current.applicationContext
    val auth: AuthViewModel = viewModel(factory = remember(context) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = AuthViewModel(
                FirebaseAuthRepository(context), AndroidAccountDataSession(context)) as T
        }
    })
    val state by auth.state.collectAsStateWithLifecycle()
    val user = state.user
    when {
        state.checkingSession -> Surface(color = PetBackground, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text("Preparando tu sesión…")
            }
        }
        user == null -> AuthenticationScreen(
            state, auth::email, auth::password, auth::confirmation, auth::changeMode, auth::submit,
            onRetrySession = auth::retrySession,
            hasExistingLocalData = context.getDatabasePath("petmin.db").exists() && AccountStorage.legacyOwner(context) == null
        )
        else -> key(user.uid) {
            // User-specific ViewModels, conversations and connections never survive sign-out.
            CompositionLocalProvider(LocalViewModelStoreOwner provides auth.accountStoreOwner) { content(user, auth::signOut) }
        }
    }
}
