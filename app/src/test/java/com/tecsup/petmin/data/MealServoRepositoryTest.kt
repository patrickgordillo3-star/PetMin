package com.tecsup.petmin.data

import androidx.lifecycle.ViewModelStore
import com.tecsup.petmin.data.esp32.*
import com.tecsup.petmin.data.ollama.*
import com.tecsup.petmin.viewmodel.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class MealServoRepositoryTest {
    @Test fun rejectedMealShowsFirmwareReasonAndDoesNotResendAnAlreadyReservedCommand() = runTest {
        val f = Fixture()
        f.completed()
        f.mqtt.reply = false
        f.mqtt.reason = "outside_window"
        val notice = f.service.openForCompletedMission(f.id)
        assertTrue(notice.contains("hora futura"))
        assertEquals("SERVO_REJECTED", f.rows.row!!.feedingStatus)
        f.service.openForCompletedMission(f.id)
        assertEquals(1, f.mqtt.calls)
    }
    @Before fun setup() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun cleanup() { Dispatchers.resetMain() }

    @Test fun fifthCorrectAnswerOpensTheScheduledMealOnceAndAwardsPointsOnce() = runTest {
        val f = Fixture()
        val vm = f.viewModel()
        val store = ViewModelStore().apply { put("learn", vm) }
        try {
            vm.startMission(f.schedule.id, f.mealTime, f.schedule.amountGrams, f.schedule.portionLevel)
            repeat(4) { index ->
                vm.selectQuizAnswer(careQuizQuestions[index].correctAnswer)
                vm.submitQuizAnswer()
                advanceUntilIdle()
            }
            assertEquals(0, f.mqtt.calls)
            vm.selectQuizAnswer(careQuizQuestions.last().correctAnswer)
            vm.submitQuizAnswer()
            assertEquals(1, f.mqtt.calls)
            assertEquals("SERVO_APPLIED", f.rows.row!!.feedingStatus)
            assertEquals(10, f.rows.row!!.pointsAwarded)
            assertTrue(vm.uiState.value.servoNotice!!.contains("confirmó"))
            vm.submitQuizAnswer()
            vm.startMission(f.schedule.id, f.mealTime, f.schedule.amountGrams, f.schedule.portionLevel)
            vm.retryMissionSave()
            assertEquals(1, f.mqtt.calls)
            assertEquals(10, f.rows.row!!.pointsAwarded)
        } finally { store.clear() }
    }

    @Test fun missionCanStartWithinItsAdvanceWindowButNotEarlier() = runTest {
        val f = Fixture()
        val vm = f.viewModel()
        val at = System.currentTimeMillis() + 45 * 60_000L
        vm.startMission(1, at, null, 50, notificationLeadMinutes = 30)
        assertNull(vm.uiState.value.mission)
        vm.startMission(1, at, null, 50, notificationLeadMinutes = 60)
        assertNotNull(vm.uiState.value.mission)
        assertEquals(at, vm.uiState.value.mission!!.scheduledAtEpochMillis)
        assertEquals(0, f.mqtt.calls)
    }

    @Test fun reopeningAMissionRestoresTheSameQuestionsAndProgressWithoutGeneratingAgain() = runTest {
        val f = Fixture()
        val first = f.viewModel()
        first.startMission(f.schedule.id, f.mealTime, 40)
        first.selectQuizAnswer(careQuizQuestions.first().correctAnswer)
        first.submitQuizAnswer()
        assertNotNull(f.rows.row!!.questionsSnapshot)
        f.generatedQuestions = f.generatedQuestions.reversed()
        val reopened = f.viewModel()
        reopened.startMission(f.schedule.id, f.mealTime, 40)
        assertEquals(1, f.generationCalls)
        assertEquals(1, reopened.uiState.value.quizScore)
        assertEquals(1, reopened.uiState.value.quizQuestionIndex)
        assertEquals(careQuizQuestions[1].prompt, reopened.currentQuizQuestion.prompt)
        assertEquals(0, f.mqtt.calls)
    }

    @Test fun legacyProgressWithoutQuestionsIsResetExplicitlyButCompletedPointsArePreserved() = runTest {
        val f = Fixture()
        f.rows.row = FeedingOccurrenceEntity(f.id, 1, f.mealTime, 40, missionStatus = "IN_PROGRESS", correctAnswers = 2)
        val vm = f.viewModel()
        vm.startMission(1, f.mealTime, 40)
        assertEquals(0, vm.uiState.value.quizScore)
        assertEquals(0, vm.uiState.value.quizQuestionIndex)
        assertNotNull(vm.uiState.value.quizNotice)
        val completed = Fixture().apply { completed() }
        val finished = completed.viewModel()
        finished.startMission(1, completed.mealTime, 40)
        assertEquals("COMPLETED", completed.rows.row!!.missionStatus)
        assertEquals(5, finished.uiState.value.quizScore)
    }

    @Test fun recoveryAfterTheFifthAnswerFinishesTheMissionOnlyOnce() = runTest {
        val f = Fixture()
        f.rows.row = FeedingOccurrenceEntity(f.id, 1, f.mealTime, 40,
            missionStatus = "IN_PROGRESS", correctAnswers = 5,
            questionsSnapshot = MissionQuestions.encode(f.generatedQuestions))
        val vm = f.viewModel()
        vm.startMission(1, f.mealTime, 40)
        assertEquals("COMPLETED", vm.uiState.value.mission!!.missionStatus)
        assertTrue(vm.uiState.value.quizAnswered)
        assertEquals(5, vm.uiState.value.quizScore)
        assertEquals(10, f.rows.row!!.pointsAwarded)
        vm.startMission(1, f.mealTime, 40)
        assertEquals(10, f.rows.row!!.pointsAwarded)
        assertEquals(0, f.generationCalls)
        assertEquals(0, f.mqtt.calls)
    }

    @Test fun restartingAfterSaveErrorDoesNotBlockFreeQuiz() = runTest {
        val f = Fixture()
        val vm = f.viewModel()
        val store = ViewModelStore().apply { put("learn", vm) }
        try {
            vm.startMission(f.schedule.id, f.mealTime, f.schedule.amountGrams, f.schedule.portionLevel)
            f.rows.failSave = true
            vm.selectQuizAnswer(careQuizQuestions.first().correctAnswer)
            vm.submitQuizAnswer()
            assertNotNull(vm.uiState.value.missionSaveError)
            vm.restartQuiz()
            vm.selectQuizAnswer(careQuizQuestions.first().correctAnswer)
            vm.submitQuizAnswer()
            vm.nextQuizQuestion()
            assertEquals(1, vm.uiState.value.quizQuestionIndex)
            assertNull(vm.uiState.value.missionSaveError)
            assertEquals(0, f.mqtt.calls)
        } finally { store.clear() }
    }

    @Test fun freeQuizWithoutPortionAndWrongAnswerNeverOpen() = runTest {
        val f = Fixture()
        val vm = f.viewModel()
        val store = ViewModelStore().apply { put("learn", vm) }
        try {
            vm.selectQuizAnswer(0)
            vm.submitQuizAnswer()
            assertEquals(0, f.mqtt.calls)
            vm.retryQuizAnswer()
            careQuizQuestions.forEachIndexed { i, question ->
                if (i > 0) vm.nextQuizQuestion()
                vm.selectQuizAnswer(question.correctAnswer)
                vm.submitQuizAnswer()
            }
            assertEquals(5, vm.uiState.value.quizScore)
            assertEquals(0, f.mqtt.calls)
        } finally { store.clear() }
    }

    @Test fun freeQuizOpensChosenPortionOnlyAfterAllFiveCorrectAnswersAndOnlyOnce() = runTest {
        val f = Fixture()
        val vm = f.viewModel()
        vm.startRandomQuiz()
        vm.selectFreeQuizPortion(40)
        careQuizQuestions.forEachIndexed { index, question ->
            assertEquals(0, f.mqtt.calls)
            vm.selectQuizAnswer(question.correctAnswer)
            if (index < careQuizQuestions.lastIndex) advanceTimeBy(2_001)
        }
        assertEquals(1, f.mqtt.calls)
        assertEquals(40, f.mqtt.lastPortion)
        assertNull(f.rows.row) // No fabricated scheduled meal or feeding points.
        assertTrue(vm.uiState.value.servoNotice!!.contains("confirmó"))
        assertFalse(vm.uiState.value.canCheckFreeOpening)
        vm.checkFreeQuizOpening()
        vm.submitQuizAnswer()
        assertEquals(1, f.mqtt.calls)
    }

    @Test fun completedFreeQuizWithoutPortionCanChooseItAndRequestFirstOpening() = runTest {
        val f = Fixture()
        val vm = f.viewModel()
        vm.startRandomQuiz()
        careQuizQuestions.forEach { vm.selectQuizAnswer(it.correctAnswer); vm.nextQuizQuestion() }
        assertEquals(0, f.mqtt.calls)
        assertTrue(vm.uiState.value.canCheckFreeOpening)
        vm.selectFreeQuizPortion(25)
        assertEquals(0, f.mqtt.calls)
        vm.checkFreeQuizOpening()
        assertEquals(1, f.mqtt.calls)
        assertEquals(25, f.mqtt.lastPortion)
    }

    @Test fun wrongAndIncompleteFreeQuizCannotOpenEvenWithChosenPortion() = runTest {
        val f = Fixture()
        val vm = f.viewModel()
        vm.selectFreeQuizPortion(50)
        vm.selectQuizAnswer(0)
        vm.checkFreeQuizOpening()
        assertEquals(0, f.mqtt.calls)
        assertTrue(f.claimedFreeQuizzes.isEmpty())
    }

    @Test fun offlineFreeQuizCanRecoverWithoutRepeatingAnswers() = runTest {
        val f = Fixture()
        val ready = f.mqtt.state.value
        f.mqtt.state.value = PetMinMqttState()
        val vm = f.viewModel()
        vm.selectFreeQuizPortion(50)
        careQuizQuestions.forEach { vm.selectQuizAnswer(it.correctAnswer); vm.nextQuizQuestion() }
        assertEquals(0, f.mqtt.calls)
        assertTrue(vm.uiState.value.canCheckFreeOpening)
        assertTrue(f.claimedFreeQuizzes.isEmpty())
        f.mqtt.state.value = ready
        vm.checkFreeQuizOpening()
        assertEquals(1, f.mqtt.calls)
        assertEquals(5, vm.uiState.value.quizScore)
    }

    @Test fun unknownFreeOpeningCannotBeRepeatedByAnotherRepository() = runTest {
        val f = Fixture().apply { mqtt.reply = null }
        val id = java.util.UUID.randomUUID().toString()
        val first = async { f.service.openForCompletedFreeQuiz(id, 50) }
        runCurrent()
        advanceTimeBy(10_001)
        assertFalse(first.await().canRetry)
        assertFalse(f.repository().openForCompletedFreeQuiz(id, 50).canRetry)
        assertEquals(1, f.mqtt.calls)
    }

    @Test fun freeOpeningFailsClosedIfReservationCannotBeSaved() = runTest {
        val f = Fixture().apply { failFreeClaim = true }
        val result = f.service.openForCompletedFreeQuiz(java.util.UUID.randomUUID().toString(), 50)
        assertTrue(result.canRetry)
        assertEquals(0, f.mqtt.calls)
    }

    @Test fun newFreeQuizRequiresNewPortionAndDoesNotReusePreviousOpening() = runTest {
        val f = Fixture()
        val vm = f.viewModel()
        repeat(2) {
            vm.startRandomQuiz()
            assertNull(vm.uiState.value.freeQuizPortionLevel)
            vm.selectFreeQuizPortion(25)
            careQuizQuestions.forEach { vm.selectQuizAnswer(it.correctAnswer); vm.nextQuizQuestion() }
        }
        assertEquals(2, f.mqtt.calls)
        assertEquals(2, f.claimedFreeQuizzes.size)
    }

    @Test fun remoteFreeQuizUsesItsSharedServerIdentityForTheOpeningReservation() = runTest {
        val f = Fixture()
        val attempt = "489fa8b6-4087-4e43-aa70-55fe91ae4f64"
        f.generatedQuestions = f.generatedQuestions.mapIndexed { index, q -> q.copy(learnAttemptId = attempt, learnQuestionId = index + 1L) }
        val vm = f.viewModel()
        vm.startRandomQuiz()
        vm.selectFreeQuizPortion(40)
        careQuizQuestions.forEach { vm.selectQuizAnswer(it.correctAnswer); vm.nextQuizQuestion() }
        assertEquals(setOf(attempt), f.claimedFreeQuizzes)
        assertEquals(1, f.mqtt.calls)
    }

    @Test fun persistedClaimPreventsDuplicateEvenWithAnotherRepository() = runTest {
        val f = Fixture().apply { completed() }
        f.service.openForCompletedMission(f.id)
        f.repository().openForCompletedMission(f.id)
        assertEquals(1, f.mqtt.calls)
    }

    @Test fun timeoutDoesNotRetryAndRemainsUnknown() = runTest {
        val f = Fixture().apply { completed(); mqtt.reply = null }
        val job = async { f.service.openForCompletedMission(f.id) }
        runCurrent()
        assertEquals("SERVO_REQUESTED", f.rows.row!!.feedingStatus)
        advanceTimeBy(10_001)
        assertTrue(job.await().contains("desconocido"))
        assertEquals("SERVO_UNKNOWN", f.rows.row!!.feedingStatus)
        f.service.openForCompletedMission(f.id)
        assertEquals(1, f.mqtt.calls)
        f.mqtt.state.value = PetMinMqttState()
        assertTrue(f.service.openForCompletedMission(f.id).contains("No se repetirá"))
        assertEquals(0, f.mqtt.restoreCalls)
    }

    @Test fun offlineDoesNotSendOrClaim() = runTest {
        val f = Fixture().apply { completed(); mqtt.state.value = PetMinMqttState() }
        assertTrue(f.service.openForCompletedMission(f.id).contains("no está disponible"))
        assertEquals(0, f.mqtt.calls)
        assertEquals("PLANNED", f.rows.row!!.feedingStatus)
    }

    @Test fun completedMissionRestoresSavedConnectionAndWaitsForLiveTelemetry() = runTest {
        val f = Fixture().apply { completed() }
        val ready = f.mqtt.state.value
        f.mqtt.state.value = PetMinMqttState()
        f.mqtt.onRestore = { f.mqtt.state.value = PetMinMqttState(sessionStarted = true) }
        val result = async { f.service.openForCompletedMission(f.id) }
        runCurrent()
        assertEquals(1, f.mqtt.restoreCalls)
        assertEquals(0, f.mqtt.calls)
        assertEquals("PLANNED", f.rows.row!!.feedingStatus)
        advanceTimeBy(12_000)
        f.mqtt.state.value = ready
        assertTrue(result.await().contains("confirmó"))
        assertEquals(1, f.mqtt.calls)
    }

    @Test fun connectionWaitTimeoutDoesNotReserveOrSendAnOpening() = runTest {
        val f = Fixture().apply { completed(); mqtt.state.value = PetMinMqttState(sessionStarted = true) }
        val result = async { f.service.openForCompletedMission(f.id) }
        advanceTimeBy(35_001)
        assertTrue(result.await().contains("servidor MQTT"))
        assertEquals(0, f.mqtt.calls)
        assertEquals("PLANNED", f.rows.row!!.feedingStatus)
    }

    @Test fun cancellingConnectionWaitDoesNotReserveTheMeal() = runTest {
        val f = Fixture().apply { completed(); mqtt.state.value = PetMinMqttState(sessionStarted = true) }
        val job = launch { f.service.openForCompletedMission(f.id) }
        runCurrent()
        job.cancelAndJoin()
        assertEquals(0, f.mqtt.calls)
        assertEquals("PLANNED", f.rows.row!!.feedingStatus)
    }

    @Test fun mealThatExpiresDuringReconnectionIsNeverSent() = runTest {
        val f = Fixture().apply { completed() }
        val ready = f.mqtt.state.value
        f.mqtt.state.value = PetMinMqttState(sessionStarted = true)
        val result = async { f.service.openForCompletedMission(f.id) }
        runCurrent()
        f.clock += 31_000
        f.mqtt.state.value = ready.copy(lastReceivedAt = f.clock)
        assertTrue(result.await().contains("dejó de estar vigente"))
        assertEquals(0, f.mqtt.calls)
        assertEquals("PLANNED", f.rows.row!!.feedingStatus)
    }

    @Test fun rejectedOrFailedPublishNeverClaimsFoodDelivery() = runTest {
        val f = Fixture().apply { completed(); mqtt.reply = false }
        f.service.openForCompletedMission(f.id)
        assertEquals("SERVO_REJECTED", f.rows.row!!.feedingStatus)
        val g = Fixture().apply { completed(); mqtt.fail = true }
        g.service.openForCompletedMission(g.id)
        assertEquals("SERVO_UNKNOWN", g.rows.row!!.feedingStatus)
        g.service.openForCompletedMission(g.id)
        assertEquals(1, g.mqtt.calls)
    }

    @Test fun pausedEditedIncompleteFutureAndPreviousDayDoNotSend() = runTest {
        for (case in 0..4) {
            val f = Fixture().apply { completed() }
            when (case) {
                0 -> f.schedule = f.schedule.copy(isActive = false)
                1 -> f.schedule = f.schedule.copy(amountGrams = 99)
                2 -> f.rows.row = f.rows.row!!.copy(missionStatus = "IN_PROGRESS", correctAnswers = 4)
                3 -> f.rows.row = f.rows.row!!.copy(scheduledAtEpochMillis = f.mealTime + 60_000)
                4 -> f.rows.row = f.rows.row!!.copy(scheduledAtEpochMillis = f.mealTime - 86_400_000)
            }
            f.service.openForCompletedMission(f.id)
            assertEquals("case $case", 0, f.mqtt.calls)
        }
    }

    @Test fun aLaterActiveMealExpiresTheEarlierOne() {
        val f = Fixture().apply { completed() }
        val later = f.schedule.copy(id = 2, timeMinutes = f.schedule.timeMinutes + 1)
        assertFalse(MealMissionPolicy.isEligible(f.rows.row!!, listOf(f.schedule, later), f.mealTime + 60_000))
        assertTrue(MealMissionPolicy.isEligible(f.rows.row!!, listOf(f.schedule, later), f.mealTime))
    }

    @Test fun visualPortionRefusesLegacyFirmwareThenSendsTheChosenLevelOnce() = runTest {
        val f = Fixture().apply {
            completed()
            schedule = schedule.copy(amountGrams = null, portionLevel = 63)
            rows.row = rows.row!!.copy(amountGrams = null, portionLevel = 63)
            mqtt.state.value = mqtt.state.value.copy(supportsChallengeFeeding = false)
        }
        assertTrue(f.service.openForCompletedMission(f.id).contains("soporte"))
        assertEquals(0, f.mqtt.calls)
        assertEquals("PLANNED", f.rows.row!!.feedingStatus)
        f.mqtt.state.value = f.mqtt.state.value.copy(supportsTimedOpen = true, supportsChallengeFeeding = true, maxOpenMs = 3_000)
        f.confirmPlan()
        assertTrue(f.service.openForCompletedMission(f.id).contains("confirmó"))
        assertEquals(f.mealTime, f.mqtt.lastOccurrence)
        assertEquals(1, f.mqtt.calls)
        assertNull(f.rows.row!!.amountGrams)
        f.service.openForCompletedMission(f.id)
        assertEquals(1, f.mqtt.calls)
    }

    @Test fun changedVisualPortionDoesNotUseAnEarlierMissionSelection() = runTest {
        val f = Fixture().apply {
            completed()
            schedule = schedule.copy(amountGrams = null, portionLevel = 80)
            rows.row = rows.row!!.copy(amountGrams = null, portionLevel = 40)
            mqtt.state.value = mqtt.state.value.copy(supportsTimedOpen = true, maxOpenMs = 3_000)
        }
        f.service.openForCompletedMission(f.id)
        assertEquals(0, f.mqtt.calls)
        assertEquals("PLANNED", f.rows.row!!.feedingStatus)
    }

    @Test fun earlyCompletionOpensOnlyInsideTheConfiguredWindow() = runTest {
        val f = Fixture().apply { completed() }
        f.clock = f.mealTime - 10 * 60_000
        f.mqtt.state.value = f.mqtt.state.value.copy(lastReceivedAt = f.clock)
        assertTrue(f.service.openForCompletedMission(f.id).contains("confirmó"))
        assertEquals(f.mealTime, f.mqtt.lastOccurrence)
        assertEquals(1, f.mqtt.calls)
        f.clock = f.mealTime
        f.mqtt.state.value = f.mqtt.state.value.copy(lastReceivedAt = f.clock)
        f.service.openForCompletedMission(f.id)
        assertEquals(1, f.mqtt.calls)
        val early = Fixture().apply { completed(); clock = mealTime - 31 * 60_000 }
        early.mqtt.state.value = early.mqtt.state.value.copy(lastReceivedAt = early.clock)
        early.service.openForCompletedMission(early.id)
        assertEquals(0, early.mqtt.calls)
        assertEquals("PLANNED", early.rows.row!!.feedingStatus)
    }

    @Test fun unconfirmedPlanNeverFallsBackToAnUntrackedOpenCommand() = runTest {
        val f = Fixture().apply { completed() }
        f.mqtt.state.value = f.mqtt.state.value.copy(scheduleVersion = "different-plan")
        assertTrue(f.service.openForCompletedMission(f.id).contains("Sincroniza"))
        assertEquals(0, f.mqtt.calls)
        assertEquals("PLANNED", f.rows.row!!.feedingStatus)
    }

    @Test fun completedQuizOfflineKeepsItsPointsAndDoesNotSendAnOpening() = runTest {
        val f = Fixture()
        f.mqtt.state.value = PetMinMqttState()
        val vm = f.viewModel()
        vm.startMission(1, f.mealTime, null, 50)
        careQuizQuestions.forEach { question ->
            vm.selectQuizAnswer(question.correctAnswer)
            vm.submitQuizAnswer()
            vm.nextQuizQuestion()
        }
        assertEquals("COMPLETED", f.rows.row!!.missionStatus)
        assertEquals(10, f.rows.row!!.pointsAwarded)
        assertEquals(0, f.mqtt.calls)
        assertTrue(vm.uiState.value.servoNotice!!.contains("no está disponible"))
    }

    @Test fun firmwareUpgradeAllowsCheckingANeverSentOpeningWithoutRepeatingTheQuizOrPoints() = runTest {
        val f = Fixture()
        f.mqtt.state.value = f.mqtt.state.value.copy(supportsChallengeFeeding = false)
        val vm = f.viewModel()
        vm.startMission(1, f.mealTime, null, 50)
        careQuizQuestions.forEach { question ->
            vm.selectQuizAnswer(question.correctAnswer)
            vm.submitQuizAnswer()
            vm.nextQuizQuestion()
        }
        assertEquals(0, f.mqtt.calls)
        assertTrue(vm.uiState.value.canCheckMealOpening)
        assertTrue(vm.uiState.value.servoNotice!!.contains("instalar la app no actualiza el ESP32"))
        assertEquals(10, f.rows.row!!.pointsAwarded)
        f.mqtt.state.value = f.mqtt.state.value.copy(supportsChallengeFeeding = true)
        f.confirmPlan()
        vm.checkCompletedMealOpening()
        assertEquals(1, f.mqtt.calls)
        assertEquals("SERVO_APPLIED", vm.uiState.value.mission!!.feedingStatus)
        assertFalse(vm.uiState.value.canCheckMealOpening)
        vm.checkCompletedMealOpening()
        assertEquals(1, f.mqtt.calls)
        assertEquals(10, f.rows.row!!.pointsAwarded)
    }

    @Test fun unknownOpeningCannotBeRepeatedWithTheCheckButtonAndFreeQuizClearsItsState() = runTest {
        val f = Fixture()
        f.mqtt.reply = null
        val vm = f.viewModel()
        vm.startMission(1, f.mealTime, null, 50)
        careQuizQuestions.forEach { question ->
            vm.selectQuizAnswer(question.correctAnswer)
            vm.submitQuizAnswer()
            vm.nextQuizQuestion()
        }
        advanceTimeBy(10_001)
        runCurrent()
        assertEquals("SERVO_UNKNOWN", vm.uiState.value.mission!!.feedingStatus)
        assertFalse(vm.uiState.value.canCheckMealOpening)
        vm.checkCompletedMealOpening()
        assertEquals(1, f.mqtt.calls)
        vm.startRandomQuiz()
        assertFalse(vm.uiState.value.canCheckMealOpening)
        assertNull(vm.uiState.value.mission)
    }

    private class Fixture {
        var clock = System.currentTimeMillis() / 60_000 * 60_000
        val mealTime = clock / 60_000 * 60_000
        private val minute = java.util.Calendar.getInstance().apply { timeInMillis = mealTime }.let {
            it.get(java.util.Calendar.HOUR_OF_DAY) * 60 + it.get(java.util.Calendar.MINUTE)
        }
        var schedule = FeedingScheduleEntity(id = 1, timeMinutes = minute, amountGrams = null, portionLevel = 50)
        val id = FeedingOccurrenceEntity.idFor(1, mealTime)
        val rows = Rows()
        val mqtt = FakeMqtt().apply { state.value = state.value.copy(lastReceivedAt = clock) }
        val scheduleDao = object : FeedingScheduleDao {
            override fun observeSchedules() = flowOf(listOf(schedule))
            override suspend fun getById(scheduleId: Long) = schedule.takeIf { it.id == scheduleId }
            override suspend fun getAllSchedules() = listOf(schedule)
            override suspend fun upsert(schedule: FeedingScheduleEntity) = schedule.id
            override suspend fun deleteByIds(scheduleIds: List<Long>) = Unit
            override suspend fun delete(schedule: FeedingScheduleEntity) = Unit
            override suspend fun setActive(scheduleId: Long, active: Boolean, updatedAt: Long) = Unit
        }
        fun confirmPlan() { mqtt.state.value = mqtt.state.value.copy(scheduleVersion = AutomaticFeedingPlan.from(listOf(schedule), 3000).version) }
        init { confirmPlan() }
        val claimedFreeQuizzes = mutableSetOf<String>()
        var failFreeClaim = false
        fun repository() = MealServoRepository(
            rows,
            rows,
            scheduleDao,
            mqtt,
            freeQuizClaims = FreeQuizOpeningClaims { if (failFreeClaim) error("storage unavailable"); claimedFreeQuizzes.add(it) },
            zoneProvider = { java.util.TimeZone.getDefault() },
            now = { clock }
        )
        val service = repository()
        fun completed() { rows.row = FeedingOccurrenceEntity(id, 1, mealTime, schedule.amountGrams, portionLevel = schedule.portionLevel, missionStatus = "COMPLETED", correctAnswers = 5) }
        var generatedQuestions = careQuizQuestions.map { OllamaQuizQuestion(it.topic, it.prompt, it.options, it.correctAnswer, it.explanation) }
        var generationCalls = 0
        fun viewModel() = LearnViewModel(object : OllamaChatRepository {
            override suspend fun sendConversation(messages: List<OllamaChatMessage>) = ""
            override suspend fun generateCareQuiz(): List<OllamaQuizQuestion> { generationCalls++; return generatedQuestions }
        }, FeedingMissionRepository(rows), service)
    }

    private class FakeMqtt : MqttRepository {
        override val state = MutableStateFlow(PetMinMqttState(brokerConnected = true, subscriptionsReady = true,
            availability = "online", servoEnabled = true, deviceSession = "test-session", lastReceivedAt = System.currentTimeMillis(), supportsTimedOpen = true, supportsScheduledFeeding = true, supportsChallengeFeeding = true, maxOpenMs = 3000))
        override val acknowledgement = MutableStateFlow<ServoAcknowledgement?>(null)
        var reply: Boolean? = true
        var reason: String? = null
        var fail = false
        var calls = 0
        var restoreCalls = 0
        var onRestore: () -> Unit = {}
        override suspend fun restore() { restoreCalls++; onRestore() }
        var lastPortion: Int? = null
        var lastOccurrence: Long? = null
        override suspend fun completeMeal(id: String, scheduleId: Long, scheduledAt: Long, version: String) {
            lastOccurrence = scheduledAt
            command(id, "completeMeal")
        }
        override suspend fun connect(password: String) = Unit
        override suspend fun disconnect() = Unit
        override suspend fun openPortion(id: String, level: Int) {
            lastPortion = level
            command(id, "open")
        }
        override suspend fun command(id: String, action: String) {
            calls++
            if (fail) error("network failure")
            reply?.let { acknowledgement.value = ServoAcknowledgement(id, action, it, reason) }
        }
    }

    private class Rows : FeedingOccurrenceDao, MealServoDao {
        var row: FeedingOccurrenceEntity? = null
        var failSave = false
        override suspend fun get(occurrenceId: String) = row?.takeIf { it.occurrenceId == occurrenceId }
        override fun observeAll() = flowOf(emptyList<FeedingOccurrenceEntity>())
        override fun observeCompletedMissions() = observeAll()
        override fun observeTotalPoints() = flowOf(0)
        override fun observeCompletedCount() = flowOf(0)
        override suspend fun insertIfAbsent(occurrence: FeedingOccurrenceEntity): Long {
            if (row != null) return -1
            row = occurrence
            return 1
        }
        override suspend fun upsert(occurrence: FeedingOccurrenceEntity) { row = occurrence }
        override suspend fun startIfPending(id: String, now: Long): Int {
            val current = row ?: return 0
            if (current.occurrenceId != id || current.missionStatus != "PENDING") return 0
            row = current.copy(missionStatus = "IN_PROGRESS", updatedAtEpochMillis = now)
            return 1
        }
        override suspend fun replaceQuestions(id: String, expected: String?, snapshot: String, now: Long): Int {
            val current = row ?: return 0
            if (current.occurrenceId != id || current.missionStatus == "COMPLETED" || current.questionsSnapshot != expected) return 0
            row = current.copy(questionsSnapshot = snapshot, correctAnswers = 0, updatedAtEpochMillis = now)
            return 1
        }
        override suspend fun completeMission(occurrenceId: String, correctAnswers: Int, completedAt: Long, points: Int): Int {
            val r = row ?: return 0
            if (r.missionStatus == "COMPLETED") return 0
            row = r.copy(missionStatus = "COMPLETED", correctAnswers = correctAnswers, pointsAwarded = points)
            return 1
        }
        override suspend fun recordCorrectAnswer(occurrenceId: String, correctAnswers: Int, updatedAt: Long): Int {
            if (failSave) error("simulated Room write failure")
            val r = row ?: return 0
            if (r.missionStatus == "COMPLETED") return 0
            row = r.copy(correctAnswers = correctAnswers)
            return 1
        }
        override suspend fun claim(id: String, now: Long): Int {
            val r = row ?: return 0
            if (r.feedingStatus != "PLANNED" || r.missionStatus != "COMPLETED" || r.correctAnswers != 5) return 0
            row = r.copy(feedingStatus = "SERVO_REQUESTED")
            return 1
        }
        override suspend fun finish(id: String, status: String, now: Long) {
            row = row!!.copy(feedingStatus = status)
        }
    }
}