package com.tecsup.petmin.data.learn

import com.google.firebase.auth.FirebaseAuth
import com.tecsup.petmin.data.ollama.OllamaChatException
import com.tecsup.petmin.data.ollama.OllamaQuizQuestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONArray
import org.json.JSONObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class LearnBankPackage(
    val id: Long,
    val name: String,
    val course: String?,
    val topic: String?,
    val questionCount: Int
)

class LearnStoreRepository(
    private val baseUrl: () -> String,
    private val token: suspend (Boolean) -> String = { force -> firebaseToken(force) },
    private val client: OkHttpClient = OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS).callTimeout(25, TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false).build(),
    private val selectedPackageIds: () -> Set<Long>? = { null }
) {
    suspend fun questions(scope: String = "free", fresh: Boolean = false): List<OllamaQuizQuestion> = withContext(Dispatchers.IO) {
        val selection = selectedPackageIds()?.filter { it > 0 }?.toSortedSet()
        val requestScope = if (scope == "free" && selection != null) "free:${selectionFingerprint(selection)}" else scope
        val endpointBuilder = (baseUrl().trimEnd('/') + "/api/v1/mobile/quiz").toHttpUrl().newBuilder()
            .addQueryParameter("scope", requestScope).addQueryParameter("fresh", fresh.toString())
        if (selection != null) {
            endpointBuilder.addQueryParameter("selectedBanks", "true")
            selection.forEach { endpointBuilder.addQueryParameter("packageId", it.toString()) }
        }
        val endpoint = endpointBuilder.build()
        suspend fun request(force: Boolean): Pair<Int, String> {
            val credential = token(force)
            val call = client.newCall(Request.Builder().url(endpoint).header("Authorization", "Bearer $credential").build())
            return suspendCancellableCoroutine { continuation ->
                continuation.invokeOnCancellation { call.cancel() }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        if (continuation.isActive) continuation.resumeWithException(OllamaChatException("No se pudo conectar con PetMin Learn. Comprueba el servidor y su dirección."))
                    }
                    override fun onResponse(call: Call, response: Response) {
                        response.use {
                            try {
                                val body = checkNotNull(response.body)
                                require(body.contentLength() <= 131_072)
                                val source = body.source()
                                require(!source.request(131_073))
                                val result = response.code to source.readUtf8()
                                if (continuation.isActive) continuation.resume(result)
                            } catch (e: Exception) {
                                if (continuation.isActive) continuation.resumeWithException(OllamaChatException("PetMin Learn devolvió una respuesta que no se pudo leer."))
                            }
                        }
                    }
                })
            }
        }
        var result = request(false)
        if (result.first == 401) result = request(true)
        when (result.first) {
            200 -> parseQuestions(result.second)
            401 -> throw OllamaChatException("La sesión no fue aceptada por PetMin Learn. Vuelve a iniciar sesión con la misma cuenta.")
            403 -> throw OllamaChatException("Tu cuenta aún no tiene un paquete habilitado. Completa una compra de prueba en PetMin Learn con el mismo correo y vuelve a intentarlo.")
            409 -> throw OllamaChatException("No hay cinco preguntas nuevas disponibles. Termina tus retos pendientes o consulta tus preguntas usadas y los paquetes en PetMin Learn.")
            503 -> throw OllamaChatException("El banco gratuito aún no tiene 45 preguntas aprobadas disponibles. Consulta al administrador de PetMin Learn.")
            else -> throw OllamaChatException("PetMin Learn no pudo preparar el juego. Comprueba que el servidor esté actualizado y en modo de prueba.")
        }
    }

    suspend fun purchasedPackages(): List<LearnBankPackage> = withContext(Dispatchers.IO) {
        val endpoint = (baseUrl().trimEnd('/') + "/api/v1/mobile/packages").toHttpUrl()
        suspend fun request(force: Boolean): Pair<Int, String> {
            val credential = token(force)
            val call = client.newCall(Request.Builder().url(endpoint).header("Authorization", "Bearer $credential").build())
            return suspendCancellableCoroutine { continuation ->
                continuation.invokeOnCancellation { call.cancel() }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        if (continuation.isActive) continuation.resumeWithException(OllamaChatException("No se pudo conectar con PetMin Learn. Revisa Internet e inténtalo otra vez."))
                    }
                    override fun onResponse(call: Call, response: Response) {
                        response.use {
                            try {
                                val body = checkNotNull(response.body)
                                require(body.contentLength() <= 524_288)
                                val source = body.source()
                                require(!source.request(524_289))
                                val result = response.code to source.readUtf8()
                                if (continuation.isActive) continuation.resume(result)
                            } catch (_: Exception) {
                                if (continuation.isActive) continuation.resumeWithException(OllamaChatException("PetMin Learn devolvió una lista de bancos que no se pudo leer."))
                            }
                        }
                    }
                })
            }
        }
        var result = request(false)
        if (result.first == 401) result = request(true)
        when (result.first) {
            200 -> parsePurchasedPackages(result.second)
            401 -> throw OllamaChatException("Inicia sesión en PetMin con el mismo correo que usaste en la tienda.")
            else -> throw OllamaChatException("No se pudieron actualizar tus bancos comprados. Comprueba el servidor PetMin Learn y vuelve a intentarlo.")
        }
    }

    internal fun parsePurchasedPackages(body: String): List<LearnBankPackage> {
        try {
            val values = JSONArray(body)
            require(values.length() <= 500)
            val packages = List(values.length()) { index ->
                val value = values.getJSONObject(index)
                val id = value.getLong("id")
                val name = value.getString("name")
                val count = value.getInt("questionCount")
                require(id > 0 && name.isNotBlank() && count >= 5)
                LearnBankPackage(id, name, value.optString("course").takeIf(String::isNotBlank),
                    value.optString("topic").takeIf(String::isNotBlank), count)
            }
            require(packages.map(LearnBankPackage::id).distinct().size == packages.size)
            return packages
        } catch (_: Exception) {
            throw OllamaChatException("PetMin Learn devolvió un listado de bancos con formato no válido.")
        }
    }

    private fun selectionFingerprint(ids: Set<Long>): String {
        val canonical = ids.sorted().joinToString(",")
        return MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
    }

    suspend fun recordAnswer(question: OllamaQuizQuestion, selected: Int): Unit = withContext(Dispatchers.IO) {
        val attempt = question.learnAttemptId ?: throw OllamaChatException("Actualiza el servidor para registrar las preguntas usadas.")
        val body = JSONObject().put("attemptId", attempt).put("questionId", checkNotNull(question.learnQuestionId))
            .put("selectedAnswer", selected).toString()
        suspend fun request(force: Boolean): Pair<Int, String> {
            val credential = token(force)
            val call = client.newCall(Request.Builder().url((baseUrl().trimEnd('/') + "/api/v1/mobile/answers").toHttpUrl())
                .header("Authorization", "Bearer $credential").post(body.toRequestBody("application/json".toMediaType())).build())
            return suspendCancellableCoroutine { continuation ->
                continuation.invokeOnCancellation { call.cancel() }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        if (continuation.isActive) continuation.resumeWithException(OllamaChatException("No se pudo guardar la respuesta. Revisa Internet y reintenta; no se avanzó de pregunta."))
                    }
                    override fun onResponse(call: Call, response: Response) {
                        response.use {
                            try {
                                val source = checkNotNull(it.body).source()
                                require(!source.request(131_073))
                                val result = it.code to source.readUtf8()
                                if (continuation.isActive) continuation.resume(result)
                            } catch (_: Exception) {
                                if (continuation.isActive) continuation.resumeWithException(OllamaChatException("No se pudo leer la confirmación de la respuesta."))
                            }
                        }
                    }
                })
            }
        }
        var result = request(false)
        if (result.first == 401) result = request(true)
        if (result.first != 200) throw OllamaChatException(if (result.first == 409) "El reto fue reemplazado o la pregunta ya se usó en otro reto. Abre un nuevo reto libre." else "No se pudo guardar la respuesta en PetMin Learn. Reintenta con la misma cuenta.")
        try {
            val receipt = JSONObject(result.second)
            require(receipt.getString("status") == "USADA" && receipt.getBoolean("correct") == (selected == question.correctAnswer))
        } catch (_: Exception) { throw OllamaChatException("La confirmación no coincide con la pregunta. Actualiza PetMin Learn.") }
    }

    internal fun parseQuestions(body: String): List<OllamaQuizQuestion> {
        try {
            val values = JSONArray(body)
            require(values.length() == 5)
            val questions = List(5) { index ->
                val value = values.getJSONObject(index)
                val options = value.getJSONArray("options")
                require(options.length() == 4)
                val choices = List(options.length()) { options.getString(it) }
                val correct = value.getInt("correctAnswer")
                require(correct in choices.indices && choices.distinct().size == choices.size && choices.all { it.isNotBlank() && it.length <= 4_000 })
                val attempt = value.optString("attemptId").takeIf { it.isNotBlank() }
                if (attempt != null) require(java.util.UUID.fromString(attempt).toString() == attempt && value.getLong("id") > 0)
                val question = OllamaQuizQuestion(value.getString("topic"), value.getString("prompt"), choices, correct, value.getString("explanation"),
                    attempt, if (attempt != null) value.getLong("id") else null, value.optBoolean("answeredCorrectly", false))
                require(listOf(question.topic, question.prompt, question.explanation).all { it.isNotBlank() && it.length <= 4_000 })
                question
            }
            require(questions.map { it.prompt }.distinct().size == 5)
            val tracked = questions.filter { it.learnAttemptId != null }
            require(tracked.isEmpty() || (tracked.size == 5 && tracked.map { it.learnAttemptId }.distinct().size == 1 &&
                tracked.map { it.learnQuestionId }.distinct().size == 5 && tracked.zipWithNext().all { (a, b) -> a.correctAnswer != b.correctAnswer }))
            return questions
        } catch (_: Exception) { throw OllamaChatException("El paquete no contiene cinco preguntas válidas. Revisa su contenido en PetMin Learn.") }
    }

    suspend fun claimFreeOpening(attemptId: String): Boolean = withContext(Dispatchers.IO) {
        require(java.util.UUID.fromString(attemptId).toString() == attemptId)
        var refreshed = false
        while (true) {
            val credential = token(refreshed)
            val request = Request.Builder().url((baseUrl().trimEnd('/') + "/api/v1/mobile/quizzes/$attemptId/opening-claim").toHttpUrl())
                .header("Authorization", "Bearer $credential").post("{}".toRequestBody("application/json".toMediaType())).build()
            client.newCall(request).execute().use { response ->
                if (response.code == 401 && !refreshed) { refreshed = true }
                else {
                    if (response.code != 200) throw OllamaChatException("No se pudo reservar la apertura de este reto en PetMin Learn.")
                    val source = checkNotNull(response.body).source()
                    require(!source.request(131_073))
                    return@withContext JSONObject(source.readUtf8()).getBoolean("claimed")
                }
            }
        }
        @Suppress("UNREACHABLE_CODE") false
    }
}

private suspend fun firebaseToken(force: Boolean): String = suspendCancellableCoroutine { continuation ->
    val user = FirebaseAuth.getInstance().currentUser
    if (user == null) {
        continuation.resumeWithException(OllamaChatException("Inicia sesión para acceder a tus paquetes."))
    } else user.getIdToken(force).addOnSuccessListener { result ->
        val token = result.token
        if (continuation.isActive) {
            if (!token.isNullOrBlank() && FirebaseAuth.getInstance().currentUser?.uid == user.uid) continuation.resume(token)
            else continuation.resumeWithException(OllamaChatException("La sesión cambió. Vuelve a abrir el juego."))
        }
    }.addOnFailureListener {
        if (continuation.isActive) continuation.resumeWithException(OllamaChatException("No se pudo validar la sesión. Comprueba Internet e inténtalo otra vez."))
    }.addOnCanceledListener { continuation.cancel() }
}
