package com.tecsup.petmin.data.ollama

interface OllamaChatRepository {
    suspend fun sendConversation(messages: List<OllamaChatMessage>): String
}

class DefaultOllamaChatRepository(
    private val api: OllamaChatApi,
    private val maxHistoryMessages: Int = 20
) : OllamaChatRepository {
    override suspend fun sendConversation(messages: List<OllamaChatMessage>): String {
        if (messages.isEmpty()) throw OllamaChatException("Escribe una pregunta antes de enviarla.")
        return api.chat(messages.takeLast(maxHistoryMessages))
    }
}
