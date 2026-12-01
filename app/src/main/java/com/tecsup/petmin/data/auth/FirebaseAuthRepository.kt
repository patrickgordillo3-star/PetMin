package com.tecsup.petmin.data.auth

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class FirebaseAuthRepository(context: Context) : AuthRepository {
    private val auth: FirebaseAuth? = runCatching {
        FirebaseApp.initializeApp(context.applicationContext)?.let(FirebaseAuth::getInstance)
    }.getOrNull()

    override val sessions = callbackFlow {
        val service = auth
        if (service == null) {
            trySend(AccountSession(configured = false))
            close()
        } else {
            val listener = FirebaseAuth.AuthStateListener { firebase ->
                val user = firebase.currentUser?.let { AccountUser(it.uid, it.email.orEmpty()) }
                trySend(AccountSession(configured = true, user = user))
            }
            service.addAuthStateListener(listener)
            awaitClose { service.removeAuthStateListener(listener) }
        }
    }

    override suspend fun signIn(email: String, password: String) = perform(AuthMode.SIGN_IN) {
        service().signInWithEmailAndPassword(email.trim(), password).awaitResult()
    }

    override suspend fun createAccount(email: String, password: String) = perform(AuthMode.CREATE_ACCOUNT) {
        service().createUserWithEmailAndPassword(email.trim(), password).awaitResult()
    }

    override suspend fun resetPassword(email: String) = perform(AuthMode.RESET_PASSWORD) {
        service().sendPasswordResetEmail(email.trim()).awaitResult()
    }

    override fun signOut() { auth?.signOut() }

    private fun service() = auth ?: throw AuthFailure("Firebase todavía no está configurado para esta app.")

    private suspend fun perform(mode: AuthMode, block: suspend () -> Any?) {
        try { block() }
        catch (e: CancellationException) { throw e }
        catch (e: AuthFailure) { throw e }
        catch (e: Exception) {
            val message = when (e) {
                is FirebaseNetworkException -> "No se pudo conectar. Revisa Internet e inténtalo de nuevo."
                is FirebaseTooManyRequestsException -> "Se hicieron demasiados intentos. Espera unos minutos."
                is FirebaseAuthException -> when (e.errorCode) {
                    "ERROR_EMAIL_ALREADY_IN_USE" -> "No se pudo crear la cuenta con ese correo. Prueba iniciar sesión o recuperar la contraseña."
                    "ERROR_WEAK_PASSWORD" -> "La contraseña no cumple los requisitos del servicio. Usa una más larga con letras y números."
                    "ERROR_USER_DISABLED" -> "Esta cuenta está deshabilitada. Contacta con la persona responsable de PetMin."
                    "ERROR_OPERATION_NOT_ALLOWED", "ERROR_CONFIGURATION_NOT_FOUND", "ERROR_INVALID_API_KEY", "ERROR_APP_NOT_AUTHORIZED", "ERROR_INVALID_APP_CREDENTIAL" -> "El servicio de cuentas no está habilitado correctamente. Revisa la configuración de Firebase."
                    else -> when (mode) {
                        AuthMode.CREATE_ACCOUNT -> "No se pudo crear la cuenta. Revisa el correo y la contraseña. Si ya tienes cuenta, elige Iniciar sesión."
                        AuthMode.RESET_PASSWORD -> "No se pudo solicitar el enlace. Revisa el correo y vuelve a intentarlo."
                        AuthMode.SIGN_IN -> "No se pudo iniciar sesión. Revisa el correo y la contraseña, o recupera el acceso."
                    }
                }
                else -> "No se pudo completar la operación. Inténtalo de nuevo."
            }
            throw AuthFailure(message)
        }
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
    addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
    addOnCanceledListener { continuation.cancel() }
}
