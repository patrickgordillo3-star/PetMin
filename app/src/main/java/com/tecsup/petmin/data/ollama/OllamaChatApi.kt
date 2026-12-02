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
    private val geminiApiKey: String = BuildConfig.GEMINI_API_KEY,
    private val geminiModel: String = BuildConfig.GEMINI_MODEL,
    ollamaBaseUrl: String = OllamaConfig.baseUrl,
    ollamaModel: String = OllamaConfig.model,
    ollamaBaseUrlProvider: (() -> String)? = null
) : OllamaChatApi {
    private val geminiApi = GeminiChatApi(apiKey = geminiApiKey, model = geminiModel)
    private val ollamaApi = OkHttpOllamaChatApi(
        baseUrl = ollamaBaseUrl,
        model = ollamaModel,
        baseUrlProvider = ollamaBaseUrlProvider
    )

    private val groqApi = GroqChatApi()

    private fun activeApi(): OllamaChatApi = when {
        geminiApiKey.isNotBlank() -> geminiApi
        BuildConfig.GROQ_API_KEY.isNotBlank() -> groqApi
        else -> ollamaApi
    }

    override suspend fun chat(messages: List<OllamaChatMessage>): String =
        activeApi().chat(messages)

    override suspend fun chatJson(messages: List<OllamaChatMessage>): String =
        activeApi().chatJson(messages)

    override suspend fun chatJson(messages: List<OllamaChatMessage>, schema: JSONObject): String =
        activeApi().chatJson(messages, schema)
}

class GeminiChatApi(
    private val apiKey: String = BuildConfig.GEMINI_API_KEY,
    private val model: String = BuildConfig.GEMINI_MODEL,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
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
                throw OllamaChatException("Falta configurar GEMINI_API_KEY en local.properties.")
            }

            val systemPrompt = messages
                .filter { it.role == "system" && it.content.isNotBlank() }
                .joinToString("\n\n") { it.content.trim() }

            val contents = JSONArray()
            messages.filter { it.role != "system" && it.content.isNotBlank() }.forEach { msg ->
                val geminiRole = if (msg.role == "assistant") "model" else "user"
                val lastObj = if (contents.length() > 0) contents.getJSONObject(contents.length() - 1) else null
                if (lastObj != null && lastObj.optString("role") == geminiRole) {
                    val parts = lastObj.getJSONArray("parts")
                    val prevText = parts.getJSONObject(0).getString("text")
                    parts.getJSONObject(0).put("text", "$prevText\n${msg.content.trim()}")
                } else {
                    contents.put(
                        JSONObject()
                            .put("role", geminiRole)
                            .put("parts", JSONArray().put(JSONObject().put("text", msg.content.trim())))
                    )
                }
            }

            if (contents.length() == 0) {
                throw OllamaChatException("Escribe una pregunta antes de enviarla.")
            }

            val generationConfig = JSONObject()
                .put("temperature", if (jsonMode) 0.1 else 0.4)
                .put("maxOutputTokens", if (jsonMode) 1400 else 512)

            if (jsonMode) {
                generationConfig.put("responseMimeType", "application/json")
            }

            val payload = JSONObject()
                .put("contents", contents)
                .put("generationConfig", generationConfig)

            if (systemPrompt.isNotBlank()) {
                payload.put(
                    "systemInstruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
                )
            }

            val candidatesToTry = buildList {
                resolvedModel?.let { add(it) }
                add(model.trim())
                add("gemini-2.5-flash-lite")
                add("gemini-2.5-flash")
                add("gemini-2.0-flash")
                add("gemini-flash-latest")
            }.filter { it.isNotBlank() && isTextChatModel(it) }.distinct().toMutableList()

            var lastTransientCode = 0
            var lastErrorDetail = ""
            var discoveredTried = false
            var index = 0

            while (index < candidatesToTry.size) {
                val candidateModel = candidatesToTry[index]
                index++

                val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$candidateModel:generateContent"
                    .toHttpUrlOrNull()
                    ?: throw OllamaChatException("El modelo de Gemini configurado no es válido.")

                val requestBody = payload.toString()
                    .toRequestBody("application/json; charset=utf-8".toMediaType())

                val request = Request.Builder()
                    .url(endpoint)
                    .addHeader("x-goog-api-key", cleanKey)
                    .post(requestBody)
                    .build()

                try {
                    val response = client.newCall(request).awaitBody()
                    val body = response.body
                    if (!response.isSuccessful) {
                        val apiDetail = runCatching {
                            JSONObject(body.orEmpty()).optJSONObject("error")?.optString("message").orEmpty()
                        }.getOrDefault("")

                        val isUnsupportedModel400 = response.code == 400 && (
                                apiDetail.contains("modalities", ignoreCase = true) ||
                                        apiDetail.contains("not supported", ignoreCase = true) ||
                                        apiDetail.contains("not found", ignoreCase = true)
                                )

                        if (response.code in listOf(404, 429, 500, 502, 503, 504) || isUnsupportedModel400) {
                            lastTransientCode = response.code
                            lastErrorDetail = apiDetail
                            if (index >= candidatesToTry.size && !discoveredTried) {
                                discoveredTried = true
                                discoverTextChatModels(cleanKey).forEach { discovered ->
                                    if (discovered !in candidatesToTry) {
                                        candidatesToTry.add(discovered)
                                    }
                                }
                            }
                            if (index < candidatesToTry.size && response.code in listOf(429, 500, 502, 503, 504)) {
                                delay(350)
                            }
                            continue
                        }

                        val userMsg = when (response.code) {
                            400, 401, 403 -> "Clave de Gemini inválida o sin permisos (${response.code}).${apiDetail.take(120)}"
                            else -> "Gemini respondió con un error (${response.code}). Inténtalo de nuevo."
                        }
                        throw OllamaChatException(userMsg.trim())
                    }

                    if (body.isNullOrBlank()) {
                        throw OllamaChatException("Gemini devolvió una respuesta vacía. Inténtalo de nuevo.")
                    }

                    try {
                        val candidates = JSONObject(body).optJSONArray("candidates")
                            ?: throw OllamaChatException("Gemini no devolvió candidatos de respuesta.")
                        if (candidates.length() == 0) {
                            throw OllamaChatException("Gemini no pudo responder esa consulta. Intenta reformularla.")
                        }
                        val parts = candidates.getJSONObject(0)
                            .getJSONObject("content")
                            .getJSONArray("parts")
                        val answer = buildString {
                            for (i in 0 until parts.length()) {
                                val text = parts.getJSONObject(i).optString("text")
                                if (text.isNotBlank()) append(text)
                            }
                        }.trim()
                        if (answer.isNotEmpty()) {
                            resolvedModel = candidateModel
                            return@withContext answer
                        }
                        throw OllamaChatException("Gemini devolvió una respuesta vacía. Inténtalo de nuevo.")
                    } catch (exception: JSONException) {
                        throw OllamaChatException("No se pudo interpretar la respuesta de Gemini.", exception)
                    }
                } catch (exception: OllamaChatException) {
                    throw exception
                } catch (exception: InterruptedIOException) {
                    throw OllamaChatException("Gemini tardó demasiado en responder. Inténtalo de nuevo.", exception)
                } catch (exception: IOException) {
                    throw OllamaChatException("Sin conexión a internet para consultar a Gemini. Verifica tu red.", exception)
                }
            }

            val finalMessage = when (lastTransientCode) {
                503, 500, 502, 504 -> "Los servidores de Gemini están muy ocupados ($lastTransientCode). Toca Reintentar en unos segundos."
                429 -> "Límite temporal de consultas alcanzado. Inténtalo en unos segundos."
                else -> "No se encontró un modelo de texto compatible en Gemini. ${lastErrorDetail.take(120)}"
            }
            throw OllamaChatException(finalMessage.trim())
        }

    private fun isTextChatModel(modelName: String): Boolean {
        val lower = modelName.lowercase()
        if (!lower.startsWith("gemini-")) return false
        val excludedTokens = listOf(
            "tts", "image", "audio", "embedding", "aqa",
            "imagen", "veo", "robotics", "computer-use", "deep-research"
        )
        return excludedTokens.none { it in lower }
    }

    private fun discoverTextChatModels(cleanKey: String): List<String> {
        val modelsUrl = "https://generativelanguage.googleapis.com/v1beta/models".toHttpUrlOrNull() ?: return emptyList()
        val request = Request.Builder()
            .url(modelsUrl)
            .addHeader("x-goog-api-key", cleanKey)
            .get()
            .build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val raw = response.body.string()
                val models = JSONObject(raw).optJSONArray("models") ?: return@use emptyList()
                val supported = mutableListOf<String>()
                for (i in 0 until models.length()) {
                    val item = models.getJSONObject(i)
                    val name = item.optString("name").removePrefix("models/")
                    val methods = item.optJSONArray("supportedGenerationMethods") ?: continue
                    var supportsGenerate = false
                    for (j in 0 until methods.length()) {
                        if (methods.optString(j) == "generateContent") {
                            supportsGenerate = true
                            break
                        }
                    }
                    if (supportsGenerate && isTextChatModel(name)) {
                        supported.add(name)
                    }
                }
                supported.sortedBy { name ->
                    when {
                        name.contains("2.5-flash-lite") -> 0
                        name.contains("2.5-flash") -> 1
                        name.contains("2.0-flash") -> 2
                        name.contains("flash") -> 3
                        else -> 4
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}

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
                    val body = it.body.source().let { source ->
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