package com.tecsup.petmin.data.ollama

import android.content.Context
import com.tecsup.petmin.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object OllamaConfig {
    const val EMULATOR_BASE_URL = "http://10.0.2.2:11434"
    const val GROQ_BASE_URL = "https://api.groq.com/openai/v1"
    const val DEFAULT_MODEL = "llama-3.3-70b-versatile"

    val baseUrl: String = EMULATOR_BASE_URL
    val apiKey: String = BuildConfig.GROQ_API_KEY
    val model: String = BuildConfig.GROQ_MODEL.ifBlank { DEFAULT_MODEL }

    private const val PREFERENCES = "petmin_ollama"
    private const val BASE_URL_KEY = "base_url"

    fun baseUrl(context: Context): String =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getString(BASE_URL_KEY, baseUrl)
            ?: baseUrl

    fun saveBaseUrl(context: Context, value: String) {
        val normalized = normalizeBaseUrl(value)
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putString(BASE_URL_KEY, normalized)
            .apply()
    }

    fun normalizeBaseUrl(value: String): String {
        val normalized = value.trim().trimEnd('/')
        val parsed = normalized.toHttpUrlOrNull()
        require(
            parsed != null &&
                    parsed.scheme in setOf("http", "https") &&
                    parsed.encodedPath == "/" &&
                    parsed.query == null &&
                    parsed.fragment == null &&
                    parsed.username.isEmpty() &&
                    parsed.password.isEmpty()
        ) { "Escribe una URL válida, por ejemplo http://192.168.1.20:11434." }
        return normalized
    }
}