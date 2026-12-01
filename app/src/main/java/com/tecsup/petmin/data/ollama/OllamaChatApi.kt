package com.tecsup.petmin.data.ollama

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit

data class OllamaChatMessage(val role: String, val content: String)

interface OllamaChatApi {
    suspend fun chat(messages: List<OllamaChatMessage>): String

    suspend fun chatJson(messages: List<OllamaChatMessage>): String = chat(messages)

    suspend fun chatJson(messages: List<OllamaChatMessage>, schema: JSONObject): String = chatJson(messages)
}

class OllamaChatException(
    val userMessage: String,
    cause: Throwable? = null
) : Exception(userMessage, cause)

class OkHttpOllamaChatApi(
    private val baseUrl: String = OllamaConfig.baseUrl,
    private val model: String = OllamaConfig.model,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .build(),
    private val baseUrlProvider: (() -> String)? = null
) : OllamaChatApi {
    override suspend fun chat(messages: List<OllamaChatMessage>): String = request(messages)

    override suspend fun chatJson(messages: List<OllamaChatMessage>): String = request(messages, jsonFormat = "json")

    override suspend fun chatJson(messages: List<OllamaChatMessage>, schema: JSONObject): String = request(messages, jsonFormat = schema)

    private suspend fun request(messages: List<OllamaChatMessage>, jsonFormat: Any? = null): String = withContext(Dispatchers.IO) {
        val configuredBaseUrl = baseUrlProvider?.invoke() ?: baseUrl
        val endpoint = (configuredBaseUrl.trim().trimEnd('/') + "/api/chat").toHttpUrlOrNull()
            ?: throw OllamaChatException("La dirección de Ollama no es válida.")
        val payload = JSONObject()
            .put("model", model)
            .put("stream", false)
            .put("options", JSONObject()
                .put("temperature", if (jsonFormat != null) 0.1 else 0.4)
                .put("num_predict", if (jsonFormat != null) 1400 else 160))
            .put("messages", JSONArray().apply {
                messages.forEach { message ->
                    put(JSONObject().put("role", message.role).put("content", message.content))
                }
            })
        if (jsonFormat != null) payload.put("format", jsonFormat)
        val requestBody = payload.toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder().url(endpoint).post(requestBody).build()

        try {
            val response = client.newCall(request).awaitBody()
            val body = response.body
            if (!response.isSuccessful) {
                val message = if (response.code == 404) {
                    "Ollama no encontró el modelo configurado. Verifica que $model esté instalado."
                } else {
                    "Ollama respondió con un error HTTP (${response.code}). Inténtalo de nuevo."
                }
                throw OllamaChatException(message)
            }
            if (body.isNullOrBlank()) {
                throw OllamaChatException("Ollama devolvió una respuesta vacía. Inténtalo de nuevo.")
            }
            try {
                val message = JSONObject(body).getJSONObject("message")
                if (message.opt("role") != "assistant") {
                    throw OllamaChatException("Ollama devolvió una respuesta con un rol inválido. Inténtalo de nuevo.")
                }
                val content = message.get("content")
                if (content !is String) {
                    throw OllamaChatException("Ollama devolvió una respuesta con un formato no válido.")
                }
                content.trim()
                    .takeIf(String::isNotEmpty)
                    ?: throw OllamaChatException("Ollama devolvió una respuesta vacía. Inténtalo de nuevo.")
            } catch (exception: JSONException) {
                throw OllamaChatException("No se pudo interpretar la respuesta de Ollama.", exception)
            }
        } catch (exception: OllamaChatException) {
            throw exception
        } catch (exception: InterruptedIOException) {
            throw OllamaChatException(
                "Ollama tardó demasiado en responder. Comprueba que el modelo esté activo e inténtalo de nuevo.",
                exception
            )
        } catch (exception: IOException) {
            throw OllamaChatException(
                "No se pudo conectar con Ollama. Verifica que ambos equipos estén en la misma Wi-Fi, configura la IP de la computadora con el engranaje del chat y permite conexiones de red local en Ollama.",
                exception
            )
        }
    }
}

private data class ChatHttpResponse(val code: Int, val body: String?) {
    val isSuccessful: Boolean get() = code in 200..299
}

/** Cancellation closes the call even when cancellation happens while the response body is being read. */
private suspend fun Call.awaitBody(): ChatHttpResponse = suspendCancellableCoroutine { continuation ->
    continuation.invokeOnCancellation { cancel() }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            if (continuation.isActive) continuation.resumeWithException(e)
        }
        override fun onResponse(call: Call, response: Response) {
            try {
                val result = response.use {
                    val body = if (!it.isSuccessful) null else it.body?.source()?.let { source ->
                        val limit = 512L * 1024
                        source.request(limit + 1)
                        if (source.buffer.size > limit) throw OllamaChatException("Ollama devolvió una respuesta demasiado grande. Inténtalo de nuevo.")
                        source.readUtf8()
                    }
                    ChatHttpResponse(it.code, body)
                }
                if (continuation.isActive) continuation.resume(result)
            } catch (failure: Exception) {
                if (continuation.isActive) continuation.resumeWithException(failure)
            }
        }
    })
}
