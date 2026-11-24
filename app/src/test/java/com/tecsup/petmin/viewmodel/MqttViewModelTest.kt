package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModelStore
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
class MqttViewModelTest {
    private val store = ViewModelStore()
    @Before fun setup() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun cleanup() { store.clear(); Dispatchers.resetMain() }
    private fun mqttTest(block: suspend TestScope.() -> Unit) = runTest {
        try { block() } finally { store.clear() }
    }
    private fun vm(repo: FakeRepository) = MqttViewModel(repo).also { store.put("mqtt", it) }

    @Test fun requiresLiveDeviceAndEnabledServo() {
        val now = System.currentTimeMillis()
        val live = PetMinMqttState(brokerConnected = true, subscriptionsReady = true, availability = "online",
            servoEnabled = true, deviceSession = "session", lastReceivedAt = now)
        assertTrue(live.canControl(now))
        assertFalse(live.copy(subscriptionsReady = false).canControl(now))
        assertFalse(live.copy(brokerConnected = false).canControl(now))
        assertFalse(live.copy(availability = "offline").canControl(now))
        assertFalse(live.copy(servoEnabled = false).canControl(now))
        assertFalse(live.copy(deviceSession = null).canControl(now))
        assertFalse(live.copy(lastReceivedAt = null).canControl(now))
        assertFalse(live.copy(lastReceivedAt = now - 65_001).canControl(now))
        assertFalse(live.copy(lastReceivedAt = now + 1).canControl(now))
    }

    @Test fun restoresSessionOnCreation() = mqttTest {
        val repo = FakeRepository()
        vm(repo)
        assertEquals(1, repo.restores)
    }

    @Test fun visualPortionNeedsFreshCapabilityAndValidDeviceLimit() = mqttTest {
        val repo = FakeRepository()
        repo.live()
        val vm = vm(repo)
        vm.openDispenserForTest(authorizedByAdult = true, portionLevel = 50)
        assertEquals(0, repo.commands)
        assertTrue(vm.controls.value.testNotice!!.contains("soporte"))
        val live = repo.state.value.copy(supportsTimedOpen = true, maxOpenMs = 3_000)
        assertTrue(live.canControlPortion(System.currentTimeMillis()))
        assertFalse(live.copy(maxOpenMs = null).canControlPortion(System.currentTimeMillis()))
        assertFalse(live.copy(maxOpenMs = 3_001).canControlPortion(System.currentTimeMillis()))
        assertFalse(live.copy(lastReceivedAt = System.currentTimeMillis() - 66_000).canControlPortion(System.currentTimeMillis()))
    }

    @Test fun confirmedManualVisualTestUsesTheSelectedLevelAndStillRequiresConfirmation() = mqttTest {
        val repo = FakeRepository().apply {
            live()
            state.value = state.value.copy(supportsTimedOpen = true, maxOpenMs = 3_000)
            reply = true
        }
        val vm = vm(repo)
        vm.openDispenserForTest(authorizedByAdult = false, portionLevel = 72)
        assertEquals(0, repo.commands)
        vm.openDispenserForTest(authorizedByAdult = true, portionLevel = 72)
        assertEquals(72, repo.lastPortion)
        assertEquals(1, repo.commands)
        assertTrue(vm.controls.value.testNotice!!.contains("confirmó"))
    }

    @Test fun reconnectingSessionDoesNotStartAnotherClient() = mqttTest {
        val repo = FakeRepository()
        repo.state.value = PetMinMqttState(sessionStarted = true)
        val vm = vm(repo)
        vm.connect("test-only")
        assertEquals(0, repo.connects)
    }

    @Test fun connectionAndRestoreExposeAuthenticationRejection() = mqttTest {
        val repo = FakeRepository().apply {
            failure = org.eclipse.paho.client.mqttv3.MqttSecurityException(5)
        }
        val vm = vm(repo)
        assertTrue(vm.controls.value.notice!!.contains("rechazó el acceso"))
        vm.connect("test-only")
        assertFalse(vm.controls.value.busy)
        assertTrue(vm.controls.value.notice!!.contains("rechazó el acceso"))
    }

    @Test fun forgettingFailedSessionAllowsConnectingWithReplacementPassword() = mqttTest {
        val repo = FakeRepository().apply {
            failure = org.eclipse.paho.client.mqttv3.MqttSecurityException(5)
        }
        val vm = vm(repo)
        assertTrue(vm.controls.value.notice!!.contains("rechazó el acceso"))
        vm.disconnect()
        assertEquals(1, repo.disconnects)
        assertTrue(vm.controls.value.notice!!.contains("eliminó"))
        repo.failure = null
        vm.connect("test-replacement-only")
        assertEquals("test-replacement-only", repo.lastPassword)
        assertFalse(vm.controls.value.busy)
    }

    @Test fun testOpeningRequiresConfirmationLiveTelemetryAndIdleMission() = mqttTest {
        val repo = FakeRepository()
        val vm = vm(repo)
        vm.openDispenserForTest(authorizedByAdult = true)
        assertEquals(0, repo.commands)
        repo.live()
        vm.openDispenserForTest(authorizedByAdult = false)
        vm.openDispenserForTest(authorizedByAdult = true, mealBusy = true)
        assertEquals(0, repo.commands)
        repo.state.value = repo.state.value.copy(lastReceivedAt = System.currentTimeMillis() - 66_000)
        vm.openDispenserForTest(authorizedByAdult = true)
        assertEquals(0, repo.commands)
    }

    @Test fun confirmedTestOpeningUsesDeviceAckAndDoesNotClaimFoodDelivery() = mqttTest {
        val repo = FakeRepository().apply { live(); reply = true }
        val vm = vm(repo)
        vm.openDispenserForTest(authorizedByAdult = true)
        assertEquals(1, repo.commands)
        assertFalse(vm.controls.value.testInProgress)
        assertFalse(vm.controls.value.busy)
        assertTrue(vm.controls.value.testNotice!!.contains("confirmó"))
        assertTrue(vm.controls.value.testNotice!!.contains("no se midió alimento"))
    }

    @Test fun duplicateTapIsIgnoredWhileWaitingAndTestNeverRetriesTimeout() = mqttTest {
        val repo = FakeRepository().apply { live() }
        val vm = vm(repo)
        vm.openDispenserForTest(authorizedByAdult = true)
        assertTrue(vm.controls.value.testInProgress)
        vm.openDispenserForTest(authorizedByAdult = true)
        repo.acknowledgement.value = ServoAcknowledgement("other-id", "open", true)
        advanceTimeBy(10_001)
        assertEquals(1, repo.commands)
        assertFalse(vm.controls.value.testInProgress)
        assertTrue(vm.controls.value.testNotice!!.contains("sin confirmación"))
    }

    @Test fun testOpeningReportsRejectedAckAndPublishFailure() = mqttTest {
        val repo = FakeRepository().apply { live(); reply = false }
        val vm = vm(repo)
        vm.openDispenserForTest(authorizedByAdult = true)
        assertTrue(vm.controls.value.testNotice!!.contains("rechazó"))
        repo.fail = true
        vm.openDispenserForTest(authorizedByAdult = true)
        assertEquals(2, repo.commands)
        assertFalse(vm.controls.value.busy)
        assertTrue(vm.controls.value.testNotice!!.contains("Resultado desconocido"))
    }

    private class FakeRepository : MqttRepository {
        override val state = MutableStateFlow(PetMinMqttState())
        override val acknowledgement = MutableStateFlow<ServoAcknowledgement?>(null)
        var failure: Exception? = null
        var restores = 0
        var connects = 0
        var disconnects = 0
        var lastPassword: String? = null
        var commands = 0
        var lastPortion: Int? = null
        var reply: Boolean? = null
        var fail = false
        fun live() { state.value = PetMinMqttState(brokerConnected = true, subscriptionsReady = true, sessionStarted = true,
            availability = "online", servoEnabled = true, deviceSession = "test-session",
            lastReceivedAt = System.currentTimeMillis()) }
        override suspend fun restore() { restores++; failure?.let { throw it } }
        override suspend fun connect(password: String) { connects++; lastPassword = password; failure?.let { throw it } }
        override suspend fun command(id: String, action: String) {
            commands++
            if (fail) error("network failure")
            reply?.let { acknowledgement.value = ServoAcknowledgement(id, action, it) }
        }
        override suspend fun openPortion(id: String, level: Int) { lastPortion = level; command(id, "open") }
        override suspend fun disconnect() { disconnects++; state.value = PetMinMqttState() }
    }
}
