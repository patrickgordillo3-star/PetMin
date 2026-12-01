package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModelStore
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.esp32.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AutomaticFeedingViewModelTest {
    private val stores = mutableListOf<ViewModelStore>()
    private val meal = FeedingScheduleEntity(id = 1, timeMinutes = 720, amountGrams = null, portionLevel = 50)
    @Before fun setup() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun cleanup() { stores.forEach { it.clear() }; Dispatchers.resetMain() }
    private fun vm(rows: MutableStateFlow<List<FeedingScheduleEntity>>, mqtt: Fake): AutomaticFeedingViewModel =
        AutomaticFeedingViewModel(rows, mqtt) { java.util.TimeZone.getTimeZone("America/Lima") }.also { value -> stores += ViewModelStore().apply { put("auto", value) }; value.requestSync() }

    @Test fun acknowledgementConfirmsConfigurationButNeverSendsAnOpenCommand() = runTest {
        val mqtt = Fake()
        val state = vm(MutableStateFlow(listOf(meal)), mqtt).state
        assertTrue(state.value.confirmed)
        assertEquals(1, mqtt.plans.size)
        assertEquals(720, mqtt.plans.single().rules.single().minute)
        assertEquals(0, mqtt.openCalls)
    }

    @Test fun clearingSchedulesSendsAnEmptyReplacementOnlyAfterCapabilityConfirmation() = runTest {
        val mqtt = Fake()
        val rows = MutableStateFlow(listOf(meal))
        val state = vm(rows, mqtt).state
        rows.value = emptyList()
        assertTrue(state.value.confirmed)
        assertTrue(mqtt.plans.last().rules.isEmpty())
        assertEquals(2, mqtt.plans.size)
    }

    @Test fun absentCapabilityOrStaleTelemetryLeavesChangesPending() = runTest {
        val mqtt = Fake().apply { state.value = state.value.copy(supportsScheduledFeeding = false) }
        val state = vm(MutableStateFlow(listOf(meal)), mqtt).state
        assertFalse(state.value.confirmed)
        assertTrue(mqtt.plans.isEmpty())
        mqtt.state.value = mqtt.state.value.copy(supportsScheduledFeeding = true, lastReceivedAt = 1)
        assertFalse(state.value.confirmed)
        assertTrue(mqtt.plans.isEmpty())
    }

    @Test fun timeoutAndRejectionNeverClaimThePlanWasStored() = runTest {
        val mqtt = Fake().apply { reply = null }
        val state = vm(MutableStateFlow(listOf(meal)), mqtt).state
        advanceTimeBy(10_001)
        runCurrent()
        assertFalse(state.value.confirmed)
        assertTrue(state.value.message.contains("No llegó"))
        assertEquals(1, mqtt.plans.size)
        val rejecting = Fake().apply { reply = false }
        assertFalse(vm(MutableStateFlow(listOf(meal)), rejecting).state.value.confirmed)
        assertEquals(0, mqtt.openCalls)
    }

    @Test fun freshConnectionCannotClearAnExistingDevicePlanWithoutAnAdultAction() = runTest {
        val mqtt = Fake()
        val vm = AutomaticFeedingViewModel(MutableStateFlow(emptyList()), mqtt)
        stores += ViewModelStore().apply { put("safe", vm) }
        assertTrue(mqtt.plans.isEmpty())
        assertFalse(vm.state.value.confirmed)
        assertTrue(vm.state.value.canSync)
        vm.requestSync()
        assertTrue(mqtt.plans.single().rules.isEmpty())
    }

    @Test fun databaseReadFailureIsVisibleAndNeverBecomesAnEmptyDevicePlan() = runTest {
        val mqtt = Fake()
        val rows = kotlinx.coroutines.flow.flow<List<FeedingScheduleEntity>> { error("simulated Room failure") }
        val vm = AutomaticFeedingViewModel(rows, mqtt)
        stores += ViewModelStore().apply { put("failure", vm) }
        assertFalse(vm.state.value.confirmed)
        assertTrue(vm.state.value.message.contains("consultar"))
        assertTrue(mqtt.plans.isEmpty())
        vm.requestSync()
        assertTrue(mqtt.plans.isEmpty())
    }

    @Test fun periodicTelemetryDoesNotCancelThePendingAcknowledgementOrResendThePlan() = runTest {
        val mqtt = Fake().apply { reply = null }
        val vm = vm(MutableStateFlow(listOf(meal)), mqtt)
        mqtt.state.value = mqtt.state.value.copy(uptimeSeconds = 20, lastReceivedAt = System.currentTimeMillis())
        assertEquals(1, mqtt.plans.size)
        advanceTimeBy(10_001); runCurrent()
        assertTrue(vm.state.value.message.contains("No llegó"))
    }

    private class Fake : MqttRepository {
        override val state = MutableStateFlow(PetMinMqttState(brokerConnected = true, subscriptionsReady = true,
            availability = "online", servoEnabled = true, deviceSession = "test-session", lastReceivedAt = System.currentTimeMillis(),
            supportsTimedOpen = true, maxOpenMs = 3000, supportsScheduledFeeding = true))
        override val acknowledgement = MutableStateFlow<ServoAcknowledgement?>(null)
        val plans = mutableListOf<AutomaticFeedingPlan>()
        var openCalls = 0
        var reply: Boolean? = true
        override suspend fun restore() = Unit
        override suspend fun connect(password: String) = Unit
        override suspend fun disconnect() = Unit
        override suspend fun command(id: String, action: String) { openCalls++ }
        override suspend fun configureSchedules(id: String, plan: AutomaticFeedingPlan) {
            plans += plan
            reply?.let { acknowledgement.value = ServoAcknowledgement(id, "configureSchedule", it) }
        }
    }
}
