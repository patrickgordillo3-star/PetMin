package com.tecsup.petmin.data.education

interface TutorRepository {
    suspend fun generateCareQuizFor(scope: String, fresh: Boolean = false): List<QuizQuestion> = generateCareQuiz()
    suspend fun recordQuizAnswer(question: QuizQuestion, selectedAnswer: Int) = Unit
    suspend fun sendConversation(messages: List<TutorMessage>): String

    suspend fun generateCareQuiz(): List<QuizQuestion> =
        throw TutorException("La generación de preguntas no está disponible en este servicio.")
}

class DefaultTutorRepository(
    private val api: TutorChatApi,
    private val maxHistoryMessages: Int = 20,
    private val questionHistory: QuizQuestionHistory = InMemoryQuizQuestionHistory(),
    private val purchasedQuiz: (suspend () -> List<QuizQuestion>)? = null,
    private val purchasedQuizFor: (suspend (String, Boolean) -> List<QuizQuestion>)? = null,
    private val purchasedAnswer: (suspend (QuizQuestion, Int) -> Unit)? = null
) : TutorRepository {
    private val tutorInstructions = """Eres un tutor educativo sobre el cuidado responsable de perros y gatos reales. Responde en español claro y cercano, con texto plano y sin Markdown. Por defecto responde en 2 o 3 frases concisas, con un máximo aproximado de 60 palabras. Amplía solo si la persona pide detalles o si hace falta para explicar una precaución de seguridad. No diagnostiques; ante síntomas preocupantes, recomienda consultar a un veterinario. No afirmes datos que no conoces ni controlarás dispositivos."""

    override suspend fun sendConversation(messages: List<TutorMessage>): String {
        if (messages.isEmpty()) throw TutorException("Escribe una pregunta antes de enviarla.")
        return api.chat(listOf(TutorMessage("system", tutorInstructions)) + messages.takeLast(maxHistoryMessages).dropWhile { it.role != "user" })
    }

    override suspend fun generateCareQuiz(): List<QuizQuestion> =
        purchasedQuiz?.invoke() ?: CareQuizQuestionBank.chooseFive(questionHistory)

    override suspend fun generateCareQuizFor(scope: String, fresh: Boolean): List<QuizQuestion> =
        purchasedQuizFor?.invoke(scope, fresh) ?: generateCareQuiz()

    override suspend fun recordQuizAnswer(question: QuizQuestion, selectedAnswer: Int) {
        if (question.learnAttemptId != null) {
            val save = purchasedAnswer ?: throw TutorException("No se pudo registrar la respuesta en PetMin Learn.")
            save(question, selectedAnswer)
        }
    }
}