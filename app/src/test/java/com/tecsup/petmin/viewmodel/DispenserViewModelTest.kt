package com.tecsup.petmin.viewmodel

import com.tecsup.petmin.data.dispenser.DispenserConfigDao
import com.tecsup.petmin.data.dispenser.DispenserConfigEntity
import com.tecsup.petmin.data.dispenser.DispenserConfigRepository
import com.tecsup.petmin.data.dispenser.DispenserConfigValidator
import com.tecsup.petmin.data.dispenser.DispenserConfigValidation
import com.tecsup.petmin.data.esp32.Esp32ConnectionRepository
import com.tecsup.petmin.data.esp32.Esp32DeviceCandidate
import com.tecsup.petmin.data.esp32.Esp32DeviceSession
import com.tecsup.petmin.data.esp32.Esp32Transport
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DispenserViewModelTest {
    @Before fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun configurationValidationAllowsNonSecretDeviceDetailsOnly() {
        assertEquals(
            DispenserConfigValidation.Valid("Comedor", "petmin.local"),
            DispenserConfigValidator.validate(" Comedor ", " petmin.local ")
        )
        assertTrue(DispenserConfigValidator.validate(" ", "petmin.local") is DispenserConfigValidation.Invalid)
        assertTrue(DispenserConfigValidator.validate("Comedor", "http://petmin.local/api") is DispenserConfigValidation.Invalid)
    }

    @Test
    fun reportsRoomConfigurationLoadFailure() = runTest {
        val fixture = Fixture()
        fixture.configDao.failObservation = true
        val viewModel = fixture.viewModel()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(DispenserConnectionStatus.ERROR, viewModel.uiState.value.status)
        assertNotNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun exposesSearchingAndDisconnectedWithoutClaimingAConnection() = runTest {
        val fixture = Fixture()
        val viewModel = fixture.viewModel()
        assertEquals(DispenserConnectionStatus.NOT_CONFIGURED, viewModel.uiState.value.status)

        viewModel.updateDeviceName("Comedor")
        viewModel.updateHostAddress("petmin.local")
        viewModel.saveConfiguration()
        assertEquals(DispenserConnectionStatus.DISCONNECTED, viewModel.uiState.value.status)
        assertEquals("Configuración local guardada. No se ha conectado ningún dispositivo.", viewModel.uiState.value.noticeMessage)

        val searchGate = CompletableDeferred<List<Esp32DeviceCandidate>>()
        fixture.transport.searchGate = searchGate
        viewModel.searchDevices()
        assertEquals(DispenserConnectionStatus.SEARCHING, viewModel.uiState.value.status)
        searchGate.complete(emptyList())
        assertEquals(DispenserConnectionStatus.DISCONNECTED, viewModel.uiState.value.status)
        assertFalse(viewModel.uiState.value.isBusy)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun adultAuthorizationAndAuthenticatedDeviceResponseGateConnectedState() = runTest {
        val fixture = Fixture()
        val viewModel = fixture.viewModel()
        viewModel.updateDeviceName("Comedor")
        viewModel.updateHostAddress("petmin.local")
        viewModel.saveConfiguration()

        viewModel.connect(authorizedByAdult = false)
        assertEquals(0, fixture.transport.connectCalls)
        assertNotNull(viewModel.uiState.value.errorMessage)
        assertEquals(DispenserConnectionStatus.DISCONNECTED, viewModel.uiState.value.status)

        val connectGate = CompletableDeferred<Esp32DeviceSession>()
        fixture.transport.connectGate = connectGate
        viewModel.connect(authorizedByAdult = true)
        assertEquals(DispenserConnectionStatus.CONNECTING, viewModel.uiState.value.status)
        connectGate.complete(Esp32DeviceSession("test-device", authenticated = true))
        assertEquals(DispenserConnectionStatus.CONNECTED, viewModel.uiState.value.status)
        fixture.transport.connectGate = null
        assertTrue(viewModel.uiState.value.noticeMessage!!.contains("autenticada"))

        fixture.transport.checkResponse = null
        viewModel.checkConnection()
        assertEquals(DispenserConnectionStatus.DISCONNECTED, viewModel.uiState.value.status)

        fixture.transport.connectResponse = Esp32DeviceSession(deviceId = "", authenticated = true)
        viewModel.connect(authorizedByAdult = true)
        assertEquals(DispenserConnectionStatus.ERROR, viewModel.uiState.value.status)
        assertNotNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun reportsSearchConnectionAndUnlinkErrors() = runTest {
        val fixture = Fixture()
        val viewModel = fixture.viewModel()
        fixture.transport.searchError = IllegalStateException("No hay protocolo configurado.")
        viewModel.searchDevices()
        assertEquals(DispenserConnectionStatus.ERROR, viewModel.uiState.value.status)
        assertEquals("No hay protocolo configurado.", viewModel.uiState.value.errorMessage)

        fixture.transport.searchError = null
        viewModel.updateDeviceName("Comedor")
        viewModel.updateHostAddress("petmin.local")
        viewModel.saveConfiguration()
        viewModel.connect(authorizedByAdult = true)
        assertEquals(DispenserConnectionStatus.CONNECTED, viewModel.uiState.value.status)
        fixture.transport.disconnectError = IllegalStateException("No respondió")
        viewModel.unlink()

        assertNull(fixture.configDao.config.value)
        assertEquals(1, fixture.transport.disconnectCalls)
        assertEquals(DispenserConnectionStatus.ERROR, viewModel.uiState.value.status)
        assertTrue(viewModel.uiState.value.errorMessage!!.contains("no se pudo confirmar"))
    }

    @Test
    fun unlinkingWithoutTransportSessionRemovesOnlyLocalConfiguration() = runTest {
        val fixture = Fixture()
        val viewModel = fixture.viewModel()
        viewModel.updateDeviceName("Comedor")
        viewModel.updateHostAddress("petmin.local")
        viewModel.saveConfiguration()

        viewModel.unlink()

        assertNull(fixture.configDao.config.value)
        assertEquals(DispenserConnectionStatus.NOT_CONFIGURED, viewModel.uiState.value.status)
        assertEquals("Configuración local eliminada.", viewModel.uiState.value.noticeMessage)
    }

    private class Fixture {
        val configDao = TestDispenserConfigDao()
        val transport = TestEsp32Transport()

        fun viewModel() = DispenserViewModel(
            DispenserConfigRepository(configDao),
            Esp32ConnectionRepository(transport)
        )
    }

    /** Test-only communication simulator. It is never included in the app source set. */
    private class TestEsp32Transport : Esp32Transport {
        var searchGate: CompletableDeferred<List<Esp32DeviceCandidate>>? = null
        var searchError: Exception? = null
        var disconnectError: Exception? = null
        var connectResponse = Esp32DeviceSession(deviceId = "test-device", authenticated = true)
        var connectGate: CompletableDeferred<Esp32DeviceSession>? = null
        var checkResponse: Esp32DeviceSession? = connectResponse
        var connectCalls = 0
        var disconnectCalls = 0

        override suspend fun discover(): List<Esp32DeviceCandidate> {
            searchError?.let { throw it }
            return searchGate?.await() ?: emptyList()
        }

        override suspend fun connect(config: DispenserConfigEntity): Esp32DeviceSession {
            connectCalls++
            return connectGate?.await() ?: connectResponse
        }

        override suspend fun checkConnection(session: Esp32DeviceSession): Esp32DeviceSession? = checkResponse

        override suspend fun disconnect(session: Esp32DeviceSession) {
            disconnectCalls++
            disconnectError?.let { throw it }
        }
    }

    private class TestDispenserConfigDao : DispenserConfigDao {
        val config = MutableStateFlow<DispenserConfigEntity?>(null)
        var failObservation = false
        override fun observeConfig(configId: Int): Flow<DispenserConfigEntity?> =
            if (failObservation) flow { throw IllegalStateException("load failed") } else config
        override suspend fun save(config: DispenserConfigEntity) { this.config.value = config }
        override suspend fun delete(configId: Int) { config.value = null }
    }

}
