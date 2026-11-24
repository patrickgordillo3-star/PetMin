package com.tecsup.petmin

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import org.junit.Rule
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.assertTrue

class PetMinNavigationTest {
    private var previousServerUrl: String? = null
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun waitForWelcomeToFinish() {
        previousServerUrl = composeRule.activity.getSharedPreferences("petmin_ollama", android.content.Context.MODE_PRIVATE)
            .getString("base_url", null)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("¡Hola, cuidador!").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @After
    fun restoreServerAddress() {
        val editor = composeRule.activity.getSharedPreferences("petmin_ollama", android.content.Context.MODE_PRIVATE).edit()
        previousServerUrl?.let { editor.putString("base_url", it) } ?: editor.remove("base_url")
        editor.commit()
    }

    @Test
    fun bottomNavigationOpensAllFiveScreens() {
        composeRule.onNodeWithText("¡Hola, cuidador!").assertIsDisplayed()

        // Select the bottom navigation item while the home screen is still visible.
        composeRule.onNodeWithTag("tabFeeding").performClick()
        composeRule.onNodeWithText("Hoy").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Aprender").performClick()
        composeRule.onNodeWithText("Chat educativo").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Hablar con la golden").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Pregunta a PetMin").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Escribe aquí…").assertIsDisplayed()

        composeRule.onNodeWithTag("tabGame").performClick()
        composeRule.onNodeWithText("Reto de cuidado").assertIsDisplayed()
        composeRule.onNodeWithTag("gameHistoryToggle").assertIsDisplayed()

        composeRule.onNodeWithTag("tabHome").performClick()
        composeRule.onNodeWithTag("tabProfile").performClick()
        composeRule.onNodeWithText("Nombre").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Inicio").performClick()
        composeRule.onNodeWithText("¡Hola, cuidador!").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Misiones en familia").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Agua fresca").performScrollTo().assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Un hogar lleno de cuidados").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("El dispensador").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun chatCanSaveALanOllamaAddress() {
        composeRule.onNodeWithText("Aprender").performClick()
        composeRule.onNodeWithContentDescription("Configurar Ollama").performClick()
        composeRule.onNodeWithTag("ollamaServerUrl")
            .performTextReplacement("http://192.168.1.23:11434")
        composeRule.onNodeWithText("Guardar").performClick()

        composeRule.onNodeWithContentDescription("Configurar Ollama").performClick()
        composeRule.onNodeWithTag("ollamaServerUrl").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").performClick()
    }

    @Test
    fun chatOffersAnimatedGoldenRetrieverAndClassicChatModes() {
        composeRule.onNodeWithText("Aprender").performClick()
        composeRule.onNodeWithText("Tutor educativo").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("golden").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("PetMin").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Tú").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("chatCharacterMode").performClick()
        assertTrue(composeRule.onAllNodesWithText("Tutor educativo").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Ver personaje").assertIsDisplayed()
    }

    @Test
    fun feedingCalendarOpensSimpleMealPlanFlow() {
        composeRule.onNodeWithTag("tabFeeding").performClick()
        composeRule.onNodeWithText("Ajustes para adultos").performScrollTo().performClick()
        composeRule.onNodeWithTag("newFeedingFab").performScrollTo().performClick()
        composeRule.onNodeWithText("Plan de alimentación").assertIsDisplayed()
        val chooseCountIsVisible = composeRule.onAllNodesWithText("¿Cuántas comidas quieres programar al día?")
            .fetchSemanticsNodes().isNotEmpty()
        if (chooseCountIsVisible) {
            composeRule.onNodeWithText("¿Cuántas comidas quieres programar al día?").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("2 comidas").performClick()
            composeRule.onNodeWithText("Comida 1").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Comida 2").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Guardar plan").performScrollTo().assertIsDisplayed()
            composeRule.onAllNodesWithText("Opciones avanzadas").get(0).performScrollTo().performClick()
            composeRule.onAllNodesWithText("Repetir todos los días").get(0).performScrollTo().assertIsDisplayed()
        } else {
            composeRule.onNodeWithText("Tu plan actual").assertIsDisplayed()
            composeRule.onNodeWithText("Añadir otra comida").performScrollTo().performClick()
            composeRule.onNodeWithText("Guardar plan").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun feedingAndChatKeepTheGameTabAccessible() {
        composeRule.onNodeWithTag("tabFeeding").performClick()
        composeRule.onNodeWithText("Rutinas con cariño").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Calendario de comidas").performScrollTo().assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Estado MQTT del ESP32").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Mi dispensador").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Historial de alimentación").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Progreso de misiones").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Aprender").performClick()
        assertTrue(composeRule.onAllNodesWithText("Reto IA").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Jugar").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Misiones en familia").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("tabHome").assertIsDisplayed()
        composeRule.onNodeWithTag("tabGame").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("gameHistoryToggle").assertIsDisplayed()
        composeRule.onNodeWithTag("tabLearn").performClick()
        composeRule.onNodeWithTag("chatHomeButton").performClick()
        composeRule.onNodeWithText("Inicio").assertIsDisplayed()
    }

    @Test
    fun gameKeepsTheAnsweredQuestionWhenSwitchingTabs() {
        composeRule.onNodeWithTag("tabGame").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Pregunta 1 de 5").fetchSemanticsNodes().isNotEmpty()
        }
        val question = com.tecsup.petmin.data.ollama.CareQuizQuestionBank.questions.first {
            composeRule.onAllNodesWithText(it.prompt).fetchSemanticsNodes().isNotEmpty()
        }
        val option = "${('A' + question.correctAnswer)}. ${question.options[question.correctAnswer]}"
        composeRule.onNodeWithText(option).performScrollTo().performClick()
        composeRule.onNodeWithText("Comprobar respuesta").performScrollTo().performClick()
        composeRule.onNodeWithTag("tabLearn").performClick()
        composeRule.onNodeWithTag("tabGame").performClick()
        composeRule.onNodeWithText(question.prompt).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Siguiente pregunta").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun emulatorPresetIsSavedOnlyAfterConfirmation() {
        composeRule.onNodeWithTag("tabLearn").performClick()
        composeRule.onNodeWithContentDescription("Configurar Ollama").performClick()
        composeRule.onNodeWithTag("ollamaEmulatorPreset").performClick()
        composeRule.onNodeWithText("Guardar").performClick()
        composeRule.onNodeWithContentDescription("Configurar Ollama").performClick()
        composeRule.onNodeWithText("http://10.0.2.2:11434").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").performClick()
    }

    @Test
    fun earlyNotificationOpensTheScheduledDateInTheCalendar() {
        val scheduledAt = System.currentTimeMillis() + 86_400_000L
        val intent = android.content.Intent(composeRule.activity, MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(com.tecsup.petmin.data.PetMinReminderScheduler.EXTRA_MISSION_ID, "early-notification-test")
            putExtra(com.tecsup.petmin.data.PetMinReminderScheduler.EXTRA_SCHEDULE_ID, Long.MAX_VALUE)
            putExtra(com.tecsup.petmin.data.PetMinReminderScheduler.EXTRA_MISSION_SCHEDULED_AT, scheduledAt)
            putExtra(com.tecsup.petmin.data.PetMinReminderScheduler.EXTRA_MISSION_AMOUNT_GRAMS, 1)
        }
        composeRule.activity.startActivity(intent)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Calendario de comidas").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tabFeeding").assertIsSelected()
        val selectedDay = com.tecsup.petmin.data.FeedingCalendarPlanner.localDateEpochDay(scheduledAt)
        val date = com.tecsup.petmin.data.FeedingCalendarPlanner.formatDate(selectedDay).replaceFirstChar { it.uppercase() }
        composeRule.onNodeWithText(date).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun settingsOpenDispenserConfigurationWithoutClaimingHardwareConnection() {
        composeRule.onNodeWithTag("dispenserSettings").performClick()
        composeRule.onNodeWithText("Estado MQTT del ESP32").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("testDispenserOpen").performScrollTo().assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Datos locales del dispensador").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Conexión local (preparación)").fetchSemanticsNodes().isEmpty())
    }
}
