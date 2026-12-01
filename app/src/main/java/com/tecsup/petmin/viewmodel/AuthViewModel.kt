package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewModelScope
import com.tecsup.petmin.data.auth.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class AuthUiState(
    val user: AccountUser? = null,
    val checkingSession: Boolean = true,
    val configured: Boolean = false,
    val mode: AuthMode = AuthMode.SIGN_IN,
    val email: String = "",
    val password: String = "",
    val confirmation: String = "",
    val busy: Boolean = false,
    val error: String? = null,
    val notice: String? = null
)

class AuthViewModel(
    private val repository: AuthRepository,
    private val dataSession: AccountDataSession
) : ViewModel() {
    private val mutable = MutableStateFlow(AuthUiState())
    val state = mutable.asStateFlow()
    val accountStoreOwner = object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }

    init {
        viewModelScope.launch {
            try {
                repository.sessions.collectLatest { session ->
                    val previous = mutable.value
                    if (!previous.checkingSession && previous.user == session.user && previous.configured == session.configured) return@collectLatest
                    // Hide outgoing content before selecting another account's local data.
                    mutable.value = mutable.value.copy(user = null, configured = session.configured, checkingSession = true,
                        email = if (session.user == null && previous.user != null) "" else previous.email,
                        password = "", confirmation = "", notice = null)
                    accountStoreOwner.viewModelStore.clear()
                    dataSession.useAccount(session.user?.uid)
                    mutable.value = mutable.value.copy(user = session.user, configured = session.configured,
                        checkingSession = false, busy = false, error = null)
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                mutable.value = mutable.value.copy(user = null, checkingSession = false, busy = false,
                    password = "", confirmation = "", error = "No se pudo preparar la sesión. Cierra y vuelve a abrir PetMin.")
            }
        }
    }

    fun changeMode(mode: AuthMode) {
        if (mutable.value.busy) return
        mutable.value = mutable.value.copy(mode = mode, password = "", confirmation = "", error = null, notice = null)
    }
    fun email(value: String) { if (!mutable.value.busy) mutable.value = mutable.value.copy(email = value.take(254), error = null, notice = null) }
    fun password(value: String) { if (!mutable.value.busy) mutable.value = mutable.value.copy(password = value.take(128), error = null) }
    fun confirmation(value: String) { if (!mutable.value.busy) mutable.value = mutable.value.copy(confirmation = value.take(128), error = null) }

    fun submit() {
        val current = mutable.value
        if (current.busy || current.checkingSession || !current.configured || current.user != null) return
        val error = AuthValidation.error(current.mode, current.email, current.password, current.confirmation)
        if (error != null) { mutable.value = current.copy(error = error); return }
        mutable.value = current.copy(busy = true, error = null, notice = null)
        viewModelScope.launch {
            try {
                when (current.mode) {
                    AuthMode.SIGN_IN -> repository.signIn(current.email.trim(), current.password)
                    AuthMode.CREATE_ACCOUNT -> repository.createAccount(current.email.trim(), current.password)
                    AuthMode.RESET_PASSWORD -> {
                        repository.resetPassword(current.email.trim())
                        mutable.value = mutable.value.copy(notice = "Si ese correo tiene una cuenta, recibirás un enlace para recuperar el acceso.")
                    }
                }
                mutable.value = mutable.value.copy(password = "", confirmation = "")
            } catch (e: CancellationException) { throw e }
            catch (e: AuthFailure) { mutable.value = mutable.value.copy(error = e.userMessage) }
            catch (_: Exception) { mutable.value = mutable.value.copy(error = "No se pudo completar la operación. Inténtalo de nuevo.") }
            finally { mutable.value = mutable.value.copy(busy = false) }
        }
    }

    fun signOut() {
        if (mutable.value.busy || mutable.value.checkingSession) return
        repository.signOut()
    }

    override fun onCleared() { accountStoreOwner.viewModelStore.clear() }
}
