package com.tecsup.petmin.data.ollama

import com.tecsup.petmin.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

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

class SmartPetMinChatApi(
    apiKey: String = BuildConfig.GROQ_API_KEY,
    model: String = BuildConfig.GROQ_MODEL
) : OllamaChatApi {
    private val cloudApi = GroqChatApi(apiKey = apiKey, model = model)

    override suspend fun chat(messages: List<OllamaChatMessage>): String =
        cloudApi.chat(messages)

    override suspend fun chatJson(messages: List<OllamaChatMessage>): String =
        cloudApi.chatJson(messages)

    override suspend fun chatJson(messages: List<OllamaChatMessage>, schema: JSONObject): String =
        cloudApi.chatJson(messages, schema)
}

class GroqChatApi(
    private val apiKey: String = BuildConfig.GROQ_API_KEY,
    private val model: String = BuildConfig.GROQ_MODEL,
    private val baseUrl: String = "https://api.groq.com/openai/v1/chat/completions",
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .build()
) : OllamaChatApi {

    @Volatile
    private var resolvedModel: String? = null

    override suspend fun chat(messages: List<OllamaChatMessage>): String =
        request(messages, jsonMode = false)

    override suspend fun chatJson(messages: List<OllamaChatMessage>): String =
        request(messages, jsonMode = true)

    override suspend fun chatJson(messages: List<OllamaChatMessage>, schema: JSONObject): String =
        request(messages, jsonMode = true)

    private suspend fun request(messages: List<OllamaChatMessage>, jsonMode: Boolean): String =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) {
                throw OllamaChatException("Falta configurar GROQ_API_KEY en local.properties.")
            }

            val validMessages = messages.filter { it.content.isNotBlank() }
            if (validMessages.none { it.role != "system" }) {
                throw OllamaChatException("Escribe una pregunta antes de enviarla.")
            }

            val endpoint = baseUrl.toHttpUrlOrNull()
                ?: throw OllamaChatException("La URL del servicio de IA no es válida.")

            val jsonMessages = JSONArray()
            if (jsonMode && validMessages.none { it.content.contains("json", ignoreCase = true) }) {
                jsonMessages.put(
                    JSONObject()
                        .put("role", "system")
                        .put("content", "Responde únicamente con un objeto JSON válido.")
                )
            }

            validMessages.forEach { msg ->
                val normalizedRole = when (msg.role) {
                    "system", "assistant", "user" -> msg.role
                    else -> "user"
                }
                jsonMessages.put(
                    JSONObject()
                        .put("role", normalizedRole)
                        .put("content", msg.content.trim())
                )
            }

            val modelsToTry = buildList {
                resolvedModel?.let { add(it) }
                add(model.trim())
                add("llama-3.3-70b-versatile")
                add("llama-3.1-8b-instant")
                add("openai/gpt-oss-120b")
            }.filter { it.isNotBlank() }.distinct().toMutableList()

            var lastTransientCode = 0
            var discoveredTried = false
            var index = 0

            while (index < modelsToTry.size) {
                val candidateModel = modelsToTry[index]
                index++

                val payload = JSONObject()
                    .put("model", candidateModel)
                    .put("messages", jsonMessages)
                    .put("temperature", if (jsonMode) 0.1 else 0.4)
                    .put("max_tokens", if (jsonMode) 2048 else 800)

                if (jsonMode) {
                    payload.put("response_format", JSONObject().put("type", "json_object"))
                }

                val request = Request.Builder()
                    .url(endpoint)
                    .addHeader("Authorization", "Bearer $cleanKey")
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()

                try {
                    val response = client.newCall(request).awaitBody()
                    val body = response.body

                    if (!response.isSuccessful) {
                        if (response.code in listOf(404, 429, 500, 502, 503, 504)) {
                            lastTransientCode = response.code
                            if (index >= modelsToTry.size && !discoveredTried) {
                                discoveredTried = true
                                discoverGroqModels(cleanKey).forEach { discovered ->
                                    if (discovered !in modelsToTry) {
                                        modelsToTry.add(discovered)
                                    }
                                }
                            }
                            if (index < modelsToTry.size && response.code in listOf(429, 500, 502, 503, 504)) {
                                delay(600)
                            }
                            continue
                        }
                        val userMsg = when (response.code) {
                            401, 403 -> "No se pudo autenticar con Groq (${response.code}). Verifica tu clave GROQ_API_KEY."
                            400 -> "La solicitud no fue aceptada por el servicio de IA (400)."
                            else -> "El servicio de IA no respondió correctamente (${response.code}). Inténtalo de nuevo."
                        }
                        throw OllamaChatException(userMsg)
                    }

                    if (body.isNullOrBlank()) {
                        throw OllamaChatException("El tutor no devolvió una respuesta. Inténtalo de nuevo.")
                    }

                    try {
                        val choices = JSONObject(body).optJSONArray("choices")
                            ?: throw OllamaChatException("No se recibió respuesta del tutor. Inténtalo de nuevo.")
                        if (choices.length() == 0) {
                            throw OllamaChatException("No pude responder esa consulta. Intenta preguntarlo de otra forma.")
                        }
                        val rawAnswer = choices.getJSONObject(0)
                            .getJSONObject("message")
                            .optString("content")
                            .trim()

                        val cleanAnswer = if (jsonMode) sanitizeJsonResponse(rawAnswer) else rawAnswer
                        if (cleanAnswer.isNotEmpty()) {
                            resolvedModel = candidateModel
                            return@withContext cleanAnswer
                        }
                        throw OllamaChatException("El tutor devolvió una respuesta vacía. Inténtalo de nuevo.")
                    } catch (exception: JSONException) {
                        throw OllamaChatException("No se pudo procesar la respuesta del tutor.", exception)
                    }
                } catch (exception: OllamaChatException) {
                    throw exception
                } catch (exception: InterruptedIOException) {
                    throw OllamaChatException("El tutor tardó demasiado en responder. Inténtalo de nuevo.", exception)
                } catch (exception: IOException) {
                    throw OllamaChatException("Sin conexión a internet. Verifica tu red e inténtalo de nuevo.", exception)
                }
            }

            val finalMessage = when (lastTransientCode) {
                429 -> "Se alcanzó el límite temporal de consultas. Espera unos segundos e inténtalo de nuevo."
                500, 502, 503, 504 -> "El servicio de IA está ocupado en este momento. Toca Reintentar en unos segundos."
                else -> "No se pudo conectar con Groq (código $lastTransientCode). Verifica que tu Wi-Fi o datos tengan acceso a internet."
            }
            throw OllamaChatException(finalMessage)
        }

    private fun discoverGroqModels(cleanKey: String): List<String> {
        val modelsUrl = "https://api.groq.com/openai/v1/models".toHttpUrlOrNull() ?: return emptyList()
        val request = Request.Builder()
            .url(modelsUrl)
            .addHeader("Authorization", "Bearer $cleanKey")
            .get()
            .build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val raw = response.body.string()
                val data = JSONObject(raw).optJSONArray("data") ?: return@use emptyList()
                val excluded = listOf("whisper", "guard", "tts", "playai", "orpheus", "safeguard")
                val supported = mutableListOf<String>()
                for (i in 0 until data.length()) {
                    val id = data.getJSONObject(i).optString("id")
                    if (id.isNotBlank() && excluded.none { id.contains(it, ignoreCase = true) }) {
                        supported.add(id)
                    }
                }
                supported
            }
        }.getOrDefault(emptyList())
    }

    private fun sanitizeJsonResponse(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        return trimmed
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    }
}

private data class ChatHttpResponse(val code: Int, val body: String?) {
    val isSuccessful: Boolean get() = code in 200..299
}

private suspend fun Call.awaitBody(): ChatHttpResponse = suspendCancellableCoroutine { continuation ->
    continuation.invokeOnCancellation { cancel() }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            if (continuation.isActive) continuation.resumeWithException(e)
        }
        override fun onResponse(call: Call, response: Response) {
            try {
                val result = response.use {
                    val body = if (!it.isSuccessful) it.body.string() else it.body.source().let { source ->
                        val limit = 512L * 1024
                        source.request(limit + 1)
                        if (source.buffer.size > limit) throw OllamaChatException("La respuesta fue demasiado grande. Inténtalo de nuevo.")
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