package com.tecsup.petmin.data.auth

import kotlinx.coroutines.flow.Flow

data class AccountUser(val uid: String, val email: String)
data class AccountSession(val configured: Boolean, val user: AccountUser? = null)

interface AuthRepository {
    val sessions: Flow<AccountSession>
    suspend fun signIn(email: String, password: String)
    suspend fun createAccount(email: String, password: String)
    suspend fun resetPassword(email: String)
    fun signOut()
}

class AuthFailure(val userMessage: String) : Exception(userMessage)

enum class AuthMode { SIGN_IN, CREATE_ACCOUNT, RESET_PASSWORD }

object AuthValidation {
    fun error(mode: AuthMode, email: String, password: String, confirmation: String): String? = when {
        email.length > 254 || !Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(email.trim()) -> "Escribe un correo electrónico válido."
        mode == AuthMode.RESET_PASSWORD -> null
        password.isEmpty() -> "Escribe tu contraseña."
        password.length > 128 -> "La contraseña no puede superar 128 caracteres."
        mode == AuthMode.CREATE_ACCOUNT && (password.length < 8 || password.isBlank()) -> "Usa una contraseña de al menos 8 caracteres, no solo espacios."
        mode == AuthMode.CREATE_ACCOUNT && password != confirmation -> "Las contraseñas no coinciden."
        else -> null
    }
}
