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
    @Before fun setup() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun cleanup() { Dispatchers.resetMain() }

    @Test fun fifthCorrectAnswerAwardsPointsWithoutOpeningAndReloadDoesNotRepeatPoints() = runTest {
        val f = Fixture()
        val vm = f.viewModel()
        val store = ViewModelStore().apply { put("learn", vm) }
        try {
            vm.startMission(f.schedule.id, f.mealTime, f.schedule.amountGrams)
            repeat(4) { index ->
                vm.selectQuizAnswer(careQuizQuestions[index].correctAnswer)
                vm.submitQuizAnswer()
                vm.nextQuizQuestion()
            }
            assertEquals(0, f.mqtt.calls)
            vm.selectQuizAnswer(careQuizQuestions.last().correctAnswer)
            vm.submitQuizAnswer()
            assertEquals(0, f.mqtt.calls)
            assertEquals("PLANNED", f.rows.row!!.feedingStatus)
            assertEquals(10, f.rows.row!!.pointsAwarded)
            assertTrue(vm.uiState.value.servoNotice!!.contains("horario"))
            vm.submitQuizAnswer()
            vm.startMission(f.schedule.id, f.mealTime, f.schedule.amountGrams)
            vm.retryMissionSave()
            assertEquals(0, f.mqtt.calls)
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

    @Test fun restartingAfterSaveErrorDoesNotBlockFreeQuiz() = runTest {
        val f = Fixture()
        val vm = f.viewModel()
        val store = ViewModelStore().apply { put("learn", vm) }
        try {
            vm.startMission(f.schedule.id, f.mealTime, f.schedule.amountGrams)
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

    @Test fun freeQuizAndWrongAnswerNeverOpen() = runTest {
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
    }

    @Test fun offlineDoesNotSendOrClaim() = runTest {
        val f = Fixture().apply { completed(); mqtt.state.value = PetMinMqttState() }
        assertTrue(f.service.openForCompletedMission(f.id).contains("no está disponible"))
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
        }
        assertTrue(f.service.openForCompletedMission(f.id).contains("soporte"))
        assertEquals(0, f.mqtt.calls)
        assertEquals("PLANNED", f.rows.row!!.feedingStatus)
        f.mqtt.state.value = f.mqtt.state.value.copy(supportsTimedOpen = true, maxOpenMs = 3_000)
        assertTrue(f.service.openForCompletedMission(f.id).contains("confirmó"))
        assertEquals(63, f.mqtt.lastPortion)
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

    private class Fixture {
        val clock = System.currentTimeMillis()
        val mealTime = clock / 60_000 * 60_000
        private val minute = java.util.Calendar.getInstance().apply { timeInMillis = mealTime }.let {
            it.get(java.util.Calendar.HOUR_OF_DAY) * 60 + it.get(java.util.Calendar.MINUTE)
        }
        var schedule = FeedingScheduleEntity(id = 1, timeMinutes = minute, amountGrams = 40)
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
        fun repository() = MealServoRepository(rows, rows, scheduleDao, mqtt) { clock }
        val service = repository()
        fun completed() { rows.row = FeedingOccurrenceEntity(id, 1, mealTime, 40, missionStatus = "COMPLETED", correctAnswers = 5) }
        fun viewModel() = LearnViewModel(object : OllamaChatRepository {
            override suspend fun sendConversation(messages: List<OllamaChatMessage>) = ""
        }, FeedingMissionRepository(rows))
    }

    private class FakeMqtt : MqttRepository {
        override val state = MutableStateFlow(PetMinMqttState(brokerConnected = true, subscriptionsReady = true,
            availability = "online", servoEnabled = true, deviceSession = "test-session", lastReceivedAt = System.currentTimeMillis()))
        override val acknowledgement = MutableStateFlow<ServoAcknowledgement?>(null)
        var reply: Boolean? = true
        var fail = false
        var calls = 0
        var lastPortion: Int? = null
        override suspend fun connect(password: String) = Unit
        override suspend fun disconnect() = Unit
        override suspend fun openPortion(id: String, level: Int) {
            lastPortion = level
            command(id, "open")
        }
        override suspend fun command(id: String, action: String) {
            calls++
            if (fail) error("network failure")
            reply?.let { acknowledgement.value = ServoAcknowledgement(id, action, it) }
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
