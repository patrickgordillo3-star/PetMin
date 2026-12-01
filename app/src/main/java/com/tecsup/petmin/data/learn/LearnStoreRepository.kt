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
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class LearnStoreRepository(
    private val baseUrl: () -> String,
    private val token: suspend (Boolean) -> String = { force -> firebaseToken(force) },
    private val client: OkHttpClient = OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS).callTimeout(25, TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false).build()
) {
    suspend fun questions(): List<OllamaQuizQuestion> = withContext(Dispatchers.IO) {
        val endpoint = (baseUrl().trimEnd('/') + "/api/v1/mobile/quiz").toHttpUrl()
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
            else -> throw OllamaChatException("PetMin Learn no pudo preparar el juego. Comprueba que el servidor esté actualizado y en modo de prueba.")
        }
    }

    internal fun parseQuestions(body: String): List<OllamaQuizQuestion> {
        try {
            val values = JSONArray(body)
            require(values.length() == 5)
            val questions = List(5) { index ->
                val value = values.getJSONObject(index)
                val options = value.getJSONArray("options")
                require(options.length() in 3..4)
                val choices = List(options.length()) { options.getString(it) }
                val correct = value.getInt("correctAnswer")
                require(correct in choices.indices && choices.distinct().size == choices.size && choices.all { it.isNotBlank() && it.length <= 4_000 })
                val question = OllamaQuizQuestion(value.getString("topic"), value.getString("prompt"), choices, correct, value.getString("explanation"))
                require(listOf(question.topic, question.prompt, question.explanation).all { it.isNotBlank() && it.length <= 4_000 })
                question
            }
            require(questions.map { it.prompt }.distinct().size == 5)
            return questions
        } catch (_: Exception) { throw OllamaChatException("El paquete no contiene cinco preguntas válidas. Revisa su contenido en PetMin Learn.") }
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
