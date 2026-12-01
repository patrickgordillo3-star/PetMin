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
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.asAndroidBitmap
import android.graphics.Bitmap
import java.io.File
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
        org.junit.Assume.assumeTrue("Las pruebas de navegación requieren una cuenta de prueba ya autenticada.",
            runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser != null }.getOrDefault(false))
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

        composeRule.onNodeWithTag("tabLearn").performClick()
        composeRule.onNodeWithText("Chat educativo").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Hablar con la golden").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Pregunta a PetMin").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Escribe aquí…").assertIsDisplayed()

        composeRule.onNodeWithTag("tabGame").performClick()
        composeRule.onNodeWithText("Reto de preguntas").assertIsDisplayed()
        composeRule.onNodeWithTag("gameHistoryToggle").performScrollTo().assertIsDisplayed()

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
        composeRule.onNodeWithTag("tabLearn").performClick()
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
        composeRule.onNodeWithTag("tabLearn").performClick()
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
        composeRule.onNodeWithTag("tabLearn").performClick()
        assertTrue(composeRule.onAllNodesWithText("Reto IA").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Jugar").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Misiones en familia").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("tabHome").assertIsDisplayed()
        composeRule.onNodeWithTag("tabGame").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("gameHistoryToggle").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tabLearn").performClick()
        composeRule.onNodeWithTag("chatHomeButton").performClick()
        composeRule.onNodeWithText("Inicio").assertIsDisplayed()
    }

    @Test
    fun gameAdvancesAutomaticallyAndKeepsProgressWhenSwitchingTabs() {
        val appContext = composeRule.activity.applicationContext
        val previousLearnUrl = com.tecsup.petmin.data.learn.LearnStoreConfig.baseUrl(appContext)
        val server = mockwebserver3.MockWebServer()
        server.start()
        val fixture = org.json.JSONArray().apply {
            com.tecsup.petmin.data.ollama.CareQuizQuestionBank.questions.take(5).forEach { question ->
                put(org.json.JSONObject().put("topic", question.topic).put("prompt", question.prompt)
                    .put("options", org.json.JSONArray(question.options + "Alternativa de prueba"))
                    .put("correctAnswer", question.correctAnswer).put("explanation", question.explanation))
            }
        }
        server.enqueue(mockwebserver3.MockResponse.Builder().code(200).body(fixture.toString()).build())
        com.tecsup.petmin.data.learn.LearnStoreConfig.save(appContext, server.url("/").toString())
        try {
        composeRule.onNodeWithTag("tabGame").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Pregunta 1 de 5").fetchSemanticsNodes().isNotEmpty()
        }
        val question = com.tecsup.petmin.data.ollama.CareQuizQuestionBank.questions.first {
            composeRule.onAllNodesWithText(it.prompt).fetchSemanticsNodes().isNotEmpty()
        }
        val option = question.options[question.correctAnswer]
        composeRule.onNodeWithText(option).performScrollTo().performClick().assertIsSelected()
        composeRule.onNodeWithText("Comprobar respuesta").assertDoesNotExist()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Pregunta 2 de 5").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Pregunta 2 de 5").assertIsDisplayed()
        composeRule.onNodeWithTag("tabLearn").performClick()
        composeRule.onNodeWithTag("tabGame").performClick()
        composeRule.onNodeWithText("Pregunta 2 de 5").assertIsDisplayed()
        composeRule.onNodeWithText("Siguiente pregunta").assertDoesNotExist()
        } finally {
            com.tecsup.petmin.data.learn.LearnStoreConfig.save(appContext, previousLearnUrl)
            server.close()
        }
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
        val activity = composeRule.activity
        // Keep the launch intent's filter identity so ActivityScenario can track teardown.
        val intent = android.content.Intent(activity.intent).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(com.tecsup.petmin.data.PetMinReminderScheduler.EXTRA_MISSION_ID, "early-notification-test")
            putExtra(com.tecsup.petmin.data.PetMinReminderScheduler.EXTRA_ACCOUNT_UID,
                com.tecsup.petmin.data.auth.AccountStorage.activeUid(activity))
            putExtra(com.tecsup.petmin.data.PetMinReminderScheduler.EXTRA_SCHEDULE_ID, Long.MAX_VALUE)
            putExtra(com.tecsup.petmin.data.PetMinReminderScheduler.EXTRA_MISSION_SCHEDULED_AT, scheduledAt)
            putExtra(com.tecsup.petmin.data.PetMinReminderScheduler.EXTRA_MISSION_AMOUNT_GRAMS, 1)
        }
        composeRule.runOnUiThread {
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
                .callActivityOnNewIntent(activity, intent)
        }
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
    @Test
    fun childFriendlyScreensRemainReadableAndNavigable() {
        val output = File(composeRule.activity.getExternalFilesDir(null), "visual-review").apply { mkdirs() }
        fun capture(name: String) {
            composeRule.waitForIdle()
            File(output, "$name.png").outputStream().use {
                composeRule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        composeRule.onNodeWithTag("homeLearn").assertIsDisplayed()
        composeRule.onNodeWithTag("homeGame").assertIsDisplayed()
        capture("inicio")
        composeRule.onNodeWithTag("homeGame").performClick()
        composeRule.onNodeWithText("Reto de preguntas").assertIsDisplayed()
        capture("juego")
        composeRule.onNodeWithTag("tabLearn").performClick()
        composeRule.onNodeWithText("Escribe aquí…").assertIsDisplayed()
        capture("aprender")
        composeRule.onNodeWithTag("tabFeeding").performClick()
        composeRule.onNodeWithText("Calendario de comidas").performScrollTo().assertIsDisplayed()
        capture("comidas")
        composeRule.onNodeWithTag("tabProfile").performClick()
        composeRule.onNodeWithText("Nombre").performScrollTo().assertIsDisplayed()
        capture("mascota")
        composeRule.onNodeWithTag("dispenserSettings").performClick()
        composeRule.onNodeWithText("Dispensador de comida").assertIsDisplayed()
        capture("adultos")
    }

    @Test
    fun widgetOpensMealsWhenTheAppIsAlreadyOnAnotherTab() {
        composeRule.onNodeWithTag("tabProfile").performClick()
        val activity = composeRule.activity
        val launch = android.content.Intent(activity.intent).apply {
            putExtra(com.tecsup.petmin.widget.PetMinHomeWidgetProvider.EXTRA_OPEN_FEEDING, true)
        }
        composeRule.runOnUiThread {
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
                .callActivityOnNewIntent(activity, launch)
        }
        composeRule.onNodeWithTag("tabFeeding").assertIsSelected()
        // Returning to another tab and recreating must not consume the widget launch again.
        composeRule.onNodeWithTag("tabGame").performClick()
        composeRule.activityRule.scenario.recreate()
        composeRule.onNodeWithTag("tabGame").assertIsSelected()
    }

}
