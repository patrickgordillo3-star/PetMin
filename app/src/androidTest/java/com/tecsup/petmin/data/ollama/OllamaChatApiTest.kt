package com.tecsup.petmin.data.ollama

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.Dispatchers
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class OllamaChatApiTest {
    @Test
    fun postsChatRequestAndParsesAssistantMessage() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(
                MockResponse.Builder()
                    .code(200)
                    .body("""{"model":"petmin-educador:latest","message":{"role":"assistant","content":"El agua limpia debe estar disponible."},"done":true}""")
                    .build()
            )
            val api = OkHttpOllamaChatApi(server.url("/").toString(), "petmin-educador:latest")

            val answer = api.chat(listOf(OllamaChatMessage("user", "¿Cómo cuido su hidratación?")))

            assertEquals("El agua limpia debe estar disponible.", answer)
            val request = server.takeRequest(1, TimeUnit.SECONDS) ?: error("No se recibió solicitud HTTP")
            assertEquals("POST", request.method)
            assertEquals("/api/chat", request.url.encodedPath)
            val payload = JSONObject(requireNotNull(request.body).utf8())
            assertEquals("petmin-educador:latest", payload.getString("model"))
            assertEquals(false, payload.getBoolean("stream"))
            assertEquals(0.4, payload.getJSONObject("options").getDouble("temperature"), 0.0)
            assertEquals(160, payload.getJSONObject("options").getInt("num_predict"))
            assertEquals("¿Cómo cuido su hidratación?", payload.getJSONArray("messages").getJSONObject(0).getString("content"))
        }
    }

    @Test
    fun requestsJsonFormatForGeneratedQuiz() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(
                MockResponse.Builder()
                    .code(200)
                    .body("""{"message":{"role":"assistant","content":"ok"}}""")
                    .build()
            )
            val api = OkHttpOllamaChatApi(server.url("/").toString(), "petmin-educador:latest")

            val schema = JSONObject().put("type", "object").put("required", org.json.JSONArray().put("questions"))
            api.chatJson(listOf(OllamaChatMessage("user", "Genera preguntas")), schema)

            val request = server.takeRequest(1, TimeUnit.SECONDS) ?: error("No se recibió solicitud HTTP")
            val payload = JSONObject(requireNotNull(request.body).utf8())
            assertEquals("object", payload.getJSONObject("format").getString("type"))
            assertEquals("questions", payload.getJSONObject("format").getJSONArray("required").getString(0))
            assertEquals(0.1, payload.getJSONObject("options").getDouble("temperature"), 0.0)
            assertEquals(1400, payload.getJSONObject("options").getInt("num_predict"))
        }
    }

    @Test
    fun rejectsMessageWithNonAssistantRole() = runBlocking {
        assertInvalidResponse(
            """{"message":{"role":"user","content":"No soy el tutor."}}""",
            "rol inválido"
        )
    }

    @Test
    fun rejectsMessageWithoutRole() = runBlocking {
        assertInvalidResponse(
            """{"message":{"content":"Respuesta sin rol."}}""",
            "rol inválido"
        )
    }

    @Test
    fun rejectsNonTextOrBlankAssistantContent() = runBlocking {
        assertInvalidResponse(
            """{"message":{"role":"assistant","content":42}}""",
            "formato no válido"
        )
        assertInvalidResponse(
            """{"message":{"role":"assistant","content":"   "}}""",
            "respuesta vacía"
        )
    }

    @Test fun cancellingARequestStopsWaitingForTheServer() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse.Builder().headersDelay(2, TimeUnit.SECONDS)
                .body("{\"message\":{\"role\":\"assistant\",\"content\":\"ok\"}}").build())
            val api = OkHttpOllamaChatApi(server.url("/").toString())
            val pending = async(Dispatchers.Default) { api.chat(listOf(OllamaChatMessage("user", "Pregunta"))) }
            assertTrue(server.takeRequest(2, TimeUnit.SECONDS) != null)
            withTimeout(1000) { pending.cancelAndJoin() }
            assertTrue(pending.isCancelled)
        }
    }

    @Test fun oversizedResponseIsReportedWithoutConsumingUnboundedMemory() = runBlocking {
        assertInvalidResponse("x".repeat(600_000), "demasiado grande")
    }

    private suspend fun assertInvalidResponse(body: String, expectedMessage: String) {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse.Builder().code(200).body(body).build())
            val api = OkHttpOllamaChatApi(server.url("/").toString(), "petmin-educador:latest")

            try {
                api.chat(listOf(OllamaChatMessage("user", "Pregunta")))
                error("Se esperaba una respuesta inválida")
            } catch (exception: OllamaChatException) {
                assertTrue(exception.userMessage.contains(expectedMessage))
            }
        }
    }

    @Test
    fun turnsHttpErrorsIntoVisibleOllamaException() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse.Builder().code(404).body("model not found").build())
            val api = OkHttpOllamaChatApi(
                baseUrl = server.url("/").toString(),
                model = "petmin-educador:latest",
                client = OkHttpClient.Builder().callTimeout(2, TimeUnit.SECONDS).build()
            )

            try {
                api.chat(listOf(OllamaChatMessage("user", "¿Qué necesita un gato?")))
                error("Se esperaba un error HTTP")
            } catch (exception: OllamaChatException) {
                assertTrue(exception.userMessage.contains("no encontró el modelo"))
            }
        }
    }

    @Test
    fun rejectsNonTextMessageContent() = runBlocking {
        val invalidContents = listOf("{}", "[]", "42", "true", "null")
        invalidContents.forEach { content ->
            MockWebServer().use { server ->
                server.start()
                server.enqueue(
                    MockResponse.Builder()
                        .code(200)
                        .body("{\"message\":{\"role\":\"assistant\",\"content\":$content}}")
                        .build()
                )
                val api = OkHttpOllamaChatApi(server.url("/").toString(), "petmin-educador:latest")

                try {
                    api.chat(listOf(OllamaChatMessage("user", "Pregunta educativa")))
                    error("Se esperaba OllamaChatException para content=$content")
                } catch (exception: OllamaChatException) {
                    assertTrue(exception.userMessage.contains("formato no válido"))
                }
            }
        }
    }

    @Test
    fun turnsHttpTimeoutIntoVisibleOllamaException() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(
                MockResponse.Builder()
                    .code(200)
                    .headersDelay(500, TimeUnit.MILLISECONDS)
                    .body("{\"message\":{\"content\":\"respuesta\"}}")
                    .build()
            )
            val api = OkHttpOllamaChatApi(
                baseUrl = server.url("/").toString(),
                model = "petmin-educador:latest",
                client = OkHttpClient.Builder()
                    .connectTimeout(1, TimeUnit.SECONDS)
                    .readTimeout(100, TimeUnit.MILLISECONDS)
                    .callTimeout(1, TimeUnit.SECONDS)
                    .build()
            )

            try {
                api.chat(listOf(OllamaChatMessage("user", "Pregunta educativa")))
                error("Se esperaba un tiempo de espera")
            } catch (exception: OllamaChatException) {
                assertTrue(exception.userMessage.contains("tardó demasiado"))
            }
        }
    }
}
