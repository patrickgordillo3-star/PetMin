package com.tecsup.petmin.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import com.tecsup.petmin.data.esp32.MqttCredentialStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.petmin.data.esp32.MqttDiagnostics
import com.tecsup.petmin.data.esp32.MqttRepository
import com.tecsup.petmin.data.esp32.PetMinMqttMonitor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MqttControlsState(
    val busy: Boolean = false,
    val testInProgress: Boolean = false,
    val testNotice: String? = null,
    val notice: String? = null
)

class MqttViewModel(internal val repository: MqttRepository) : ViewModel() {
    companion object {
        fun factory(context: Context) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                MqttViewModel(PetMinMqttMonitor(MqttCredentialStore(context.applicationContext))) as T
        }
    }
    val state = repository.state
    private val _controls = MutableStateFlow(MqttControlsState())
    val controls: StateFlow<MqttControlsState> = _controls.asStateFlow()

    init {
        _controls.update { it.copy(busy = true) }
        viewModelScope.launch {
            try { repository.restore() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                _controls.update { it.copy(notice = MqttDiagnostics.connectionError(e)) }
            } finally { _controls.update { it.copy(busy = false) } }
        }
    }

    fun connect(password: String) {
        if (_controls.value.busy || state.value.sessionStarted) return
        _controls.update { it.copy(busy = true, notice = null) }
        viewModelScope.launch {
            try {
                repository.connect(password)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _controls.update { it.copy(notice = MqttDiagnostics.connectionError(e)) }
            } finally {
                _controls.update { it.copy(busy = false) }
            }
        }
    }

    /** Únicamente invocado por la confirmación manual en Configuración. */
    fun openDispenserForTest(authorizedByAdult: Boolean, mealBusy: Boolean = false, portionLevel: Int? = null) {
        if (_controls.value.busy) return
        if (!authorizedByAdult) {
            _controls.update { it.copy(testNotice = "Confirma la prueba física antes de abrir el dispensador.") }
            return
        }
        if (mealBusy) {
            _controls.update { it.copy(testNotice = "Espera a que termine la misión o su solicitud de apertura.") }
            return
        }
        if (!state.value.canControl(System.currentTimeMillis())) {
            _controls.update { it.copy(testNotice = "No se puede probar: se requiere MQTT, ESP32 online y telemetría reciente con servo habilitado.") }
            return
        }
        if (portionLevel != null && (!com.tecsup.petmin.data.VisualPortion.isValid(portionLevel) || !state.value.canControlPortion(System.currentTimeMillis()))) {
            _controls.update { it.copy(testNotice = "El ESP32 no confirmó soporte para porciones visuales. Actualiza el firmware; no se envió ninguna orden.") }
            return
        }
        _controls.update { it.copy(busy = true, testInProgress = true, testNotice = "Enviando prueba al ESP32…") }
        viewModelScope.launch {
            val id = UUID.randomUUID().toString()
            try {
                if (portionLevel != null) repository.openPortion(id, portionLevel)
                else repository.command(id, "open")
                _controls.update { it.copy(testNotice = "Prueba enviada. Esperando confirmación del ESP32…") }
                val ack = withTimeoutOrNull(10_000) {
                    repository.acknowledgement.first { it?.id == id && it.action == "open" }
                }
                _controls.update { it.copy(testNotice = when {
                    ack == null -> "Prueba sin confirmación. Resultado desconocido; la orden no se repetirá automáticamente."
                    ack.applied -> "El ESP32 confirmó la orden de apertura de prueba. El firmware realiza el cierre automático; no se midió alimento entregado."
                    else -> "El ESP32 rechazó la apertura de prueba."
                }) }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                _controls.update { it.copy(testNotice = "No se pudo confirmar la prueba. Resultado desconocido; no se repetirá automáticamente.") }
            } finally { _controls.update { it.copy(busy = false, testInProgress = false) } }
        }
    }

    fun disconnect() {
        if (_controls.value.busy) return
        _controls.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                repository.disconnect()
                _controls.update { it.copy(testNotice = null, notice = "Conexión cerrada. Se eliminó la credencial MQTT guardada.") }
            }
            catch (_: Exception) {
                _controls.update { it.copy(notice = "Se cerró MQTT, pero no se pudo borrar la credencial guardada.") }
            } finally { _controls.update { it.copy(busy = false) } }
        }
    }

    override fun onCleared() {
        // El cierre de red no bloquea el hilo principal.
        val cleanup = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        cleanup.launch { repository.close() }
    }
}
