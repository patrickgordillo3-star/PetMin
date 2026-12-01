package com.tecsup.petmin.data.ollama

interface OllamaChatRepository {
    suspend fun sendConversation(messages: List<OllamaChatMessage>): String

    suspend fun generateCareQuiz(): List<OllamaQuizQuestion> =
        throw OllamaChatException("La generación de preguntas no está disponible en este servicio.")
}

class DefaultOllamaChatRepository(
    private val api: OllamaChatApi,
    private val maxHistoryMessages: Int = 20,
    private val questionHistory: QuizQuestionHistory = InMemoryQuizQuestionHistory(),
    private val purchasedQuiz: (suspend () -> List<OllamaQuizQuestion>)? = null
) : OllamaChatRepository {
    private val tutorInstructions = """Eres un tutor educativo sobre el cuidado responsable de perros y gatos reales. Responde en español claro y cercano, con texto plano y sin Markdown. Por defecto responde en 2 o 3 frases concisas, con un máximo aproximado de 60 palabras. Amplía solo si la persona pide detalles o si hace falta para explicar una precaución de seguridad. No diagnostiques; ante síntomas preocupantes, recomienda consultar a un veterinario. No afirmes datos que no conoces ni controlarás dispositivos."""

    override suspend fun sendConversation(messages: List<OllamaChatMessage>): String {
        if (messages.isEmpty()) throw OllamaChatException("Escribe una pregunta antes de enviarla.")
        return api.chat(listOf(OllamaChatMessage("system", tutorInstructions)) + messages.takeLast(maxHistoryMessages).dropWhile { it.role != "user" })
    }

    override suspend fun generateCareQuiz(): List<OllamaQuizQuestion> =
        purchasedQuiz?.invoke() ?: CareQuizQuestionBank.chooseFive(questionHistory)
}
