package com.tecsup.petmin.data.learn

import com.tecsup.petmin.data.ollama.OllamaChatException
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.TimeUnit

class LearnStoreRepositoryTest {
    @Test fun freeOpeningClaimsAreAuthorizedAndCannotBeGrantedTwice() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse.Builder().code(200).body("{\"claimed\":true}").build())
            server.enqueue(MockResponse.Builder().code(200).body("{\"claimed\":false}").build())
            val repository = LearnStoreRepository({ server.url("/").toString() }, { "test-token" })
            val id = "6497cfde-21ca-4b83-a065-9b378fda7299"
            assertTrue(repository.claimFreeOpening(id))
            assertFalse(repository.claimFreeOpening(id))
            assertEquals("/api/v1/mobile/quizzes/$id/opening-claim", server.takeRequest(1, TimeUnit.SECONDS)!!.url.encodedPath)
        }
    }

    @Test fun trackedQuestionAnswersArePostedWithTheirOriginalIdentity() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            val body = JSONArray(payload())
            repeat(5) { i -> body.getJSONObject(i).put("id", i + 1).put("attemptId", "29bb713c-f03a-4868-886c-75cd96b063ea").put("correctAnswer", i % 4) }
            server.enqueue(MockResponse.Builder().code(200).body(body.toString()).build())
            server.enqueue(MockResponse.Builder().code(200).body("{\"correct\":true,\"status\":\"USADA\"}").build())
            val repository = LearnStoreRepository({ server.url("/").toString() }, { "test-token" })
            val question = repository.questions("free", false).first()
            repository.recordAnswer(question, question.correctAnswer)
            val download = server.takeRequest(1, TimeUnit.SECONDS)!!
            assertEquals("false", download.url.queryParameter("fresh"))
            val answer = server.takeRequest(1, TimeUnit.SECONDS)!!
            assertEquals("POST", answer.method)
            assertEquals("/api/v1/mobile/answers", answer.url.encodedPath)
            assertEquals("Bearer test-token", answer.headers["Authorization"])
        }
    }

    private fun payload() = JSONArray().apply {
        repeat(5) { index -> put(JSONObject().put("id", index).put("topic", "English").put("prompt", "Question $index")
            .put("options", JSONArray(listOf("One", "Two", "Three", "Four"))).put("correctAnswer", 3).put("explanation", "Explanation")) }
    }.toString()

    @Test fun sendsOnlyTheSessionTokenAndReadsFourAlternatives() = runBlocking {
        MockWebServer().use { server ->
            server.start(); server.enqueue(MockResponse.Builder().code(200).body(payload()).build())
            val repository = LearnStoreRepository({ server.url("/").toString() }, { "test-token" })
            assertEquals(4, repository.questions().first().options.size)
            val request = server.takeRequest(1, TimeUnit.SECONDS)!!
            assertEquals("Bearer test-token", request.headers["Authorization"])
            assertEquals("/api/v1/mobile/quiz", request.url.encodedPath)
        }
    }
    @Test fun renewsTheTokenOnceAfterUnauthorized() = runBlocking {
        MockWebServer().use { server ->
            server.start(); server.enqueue(MockResponse.Builder().code(401).build()); server.enqueue(MockResponse.Builder().code(200).body(payload()).build())
            val refreshes = mutableListOf<Boolean>()
            val repository = LearnStoreRepository({ server.url("/").toString() }, { refreshes += it; "test-token" })
            assertEquals(5, repository.questions().size)
            assertEquals(listOf(false, true), refreshes)
        }
    }
    @Test fun missingPurchaseNeverProducesFallbackQuestions() = runBlocking {
        MockWebServer().use { server ->
            server.start(); server.enqueue(MockResponse.Builder().code(403).build())
            try { LearnStoreRepository({ server.url("/").toString() }, { "test-token" }).questions(); fail("No entitlement") }
            catch (e: OllamaChatException) { assertTrue(e.userMessage.contains("paquete")) }
        }
    }
}
