package com.tecsup.petmin.data.education

import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class SmartPetMinChatApiTest {
    private class FakeApi(private val response: String) : TutorChatApi {
        var calls = 0
        override suspend fun chat(messages: List<TutorMessage>): String { calls++; return response }
        override suspend fun chatJson(messages: List<TutorMessage>): String { calls++; return response }
    }

    @Test fun configuredGeminiIsPreferredAndGroqIsNotCalled() = runTest {
        val gemini = FakeApi("gemini response")
        val groq = FakeApi("groq response")
        val api = SmartPetMinChatApi(geminiApiKey = "configured", groqApiKey = "configured", geminiApi = gemini, groqApi = groq)
        assertEquals("gemini response", api.chat(listOf(TutorMessage("user", "Pregunta"))))
        assertEquals(1, gemini.calls)
        assertEquals(0, groq.calls)
    }

    @Test fun configuredGroqWorksWhenGeminiIsAbsent() = runTest {
        val gemini = FakeApi("gemini response")
        val groq = FakeApi("groq response")
        val api = SmartPetMinChatApi(geminiApiKey = "  ", groqApiKey = "configured", geminiApi = gemini, groqApi = groq)
        assertEquals("groq response", api.chatJson(listOf(TutorMessage("user", "Pregunta"))))
        assertEquals(0, gemini.calls)
        assertEquals(1, groq.calls)
    }

    @Test fun missingKeysProduceAnExplicitConfigurationErrorWithoutCallingAnyService() = runTest {
        val gemini = FakeApi("unused")
        val groq = FakeApi("unused")
        val api = SmartPetMinChatApi(geminiApiKey = "", groqApiKey = "", geminiApi = gemini, groqApi = groq)
        try { api.chat(listOf(TutorMessage("user", "Pregunta"))); fail("Missing keys must not produce an answer") }
        catch (e: TutorException) { assertTrue(e.userMessage.contains("Gemini o Groq")) }
        assertEquals(0, gemini.calls + groq.calls)
    }

    @Test fun providerFailureIsPreservedWithoutGeneratingASimulatedAnswer() = runTest {
        val failure = TutorException("Servicio temporalmente no disponible")
        val failing = object : TutorChatApi {
            override suspend fun chat(messages: List<TutorMessage>): String = throw failure
        }
        val groq = FakeApi("unused")
        val api = SmartPetMinChatApi(geminiApiKey = "configured", groqApiKey = "", geminiApi = failing, groqApi = groq)
        try { api.chat(listOf(TutorMessage("user", "Pregunta"))); fail("Provider error must remain visible") }
        catch (e: TutorException) { assertSame(failure, e) }
        assertEquals(0, groq.calls)
    }
}
