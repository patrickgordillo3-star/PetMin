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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MqttControlsState(
    val busy: Boolean = false,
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
    val controls = _controls.asStateFlow()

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

    fun disconnect() {
        if (_controls.value.busy) return
        _controls.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                repository.disconnect()
                _controls.update { it.copy(notice = "Conexión cerrada. Se eliminó la credencial MQTT guardada.") }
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
