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

    private class FakeRepository : MqttRepository {
        override val state = MutableStateFlow(PetMinMqttState())
        override val acknowledgement = MutableStateFlow<ServoAcknowledgement?>(null)
        var failure: Exception? = null
        var restores = 0
        var connects = 0
        var disconnects = 0
        var lastPassword: String? = null
        var commands = 0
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
        override suspend fun disconnect() { disconnects++; state.value = PetMinMqttState() }
    }
}
