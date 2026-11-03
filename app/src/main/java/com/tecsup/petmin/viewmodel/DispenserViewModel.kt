package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.petmin.data.dispenser.DispenserConfigEntity
import com.tecsup.petmin.data.dispenser.DispenserConfigRepository
import com.tecsup.petmin.data.dispenser.DispenserConfigValidation
import com.tecsup.petmin.data.dispenser.DispenserConfigValidator
import com.tecsup.petmin.data.esp32.Esp32ConnectionRepository
import com.tecsup.petmin.data.esp32.Esp32DeviceCandidate
import com.tecsup.petmin.data.esp32.Esp32DeviceSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

enum class DispenserConnectionStatus(val label: String) {
    NOT_CONFIGURED("No configurado"),
    SEARCHING("Buscando"),
    CONNECTING("Conectando"),
    CONNECTED("Conectado"),
    DISCONNECTED("Desconectado"),
    ERROR("Error")
}

data class DispenserUiState(
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val config: DispenserConfigEntity? = null,
    val deviceName: String = "",
    val hostAddress: String = "",
    val status: DispenserConnectionStatus = DispenserConnectionStatus.NOT_CONFIGURED,
    val candidates: List<Esp32DeviceCandidate> = emptyList(),
    val errorMessage: String? = null,
    val noticeMessage: String? = null
)

class DispenserViewModel(
    private val configRepository: DispenserConfigRepository,
    private val connectionRepository: Esp32ConnectionRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(DispenserUiState())
    val uiState: StateFlow<DispenserUiState> = _uiState.asStateFlow()
    private var session: Esp32DeviceSession? = null
    private var observeJob: Job? = null

    init { observeConfig() }

    fun updateDeviceName(value: String) = updateDraft { copy(deviceName = value, errorMessage = null, noticeMessage = null) }
    fun updateHostAddress(value: String) = updateDraft { copy(hostAddress = value, errorMessage = null, noticeMessage = null) }
    fun selectCandidate(candidate: Esp32DeviceCandidate) = updateDraft {
        copy(deviceName = candidate.deviceName, hostAddress = candidate.hostAddress, errorMessage = null, noticeMessage = null)
    }

    fun saveConfiguration() {
        val current = _uiState.value
        if (current.isBusy || current.isLoading || session != null) return
        when (val validation = DispenserConfigValidator.validate(current.deviceName, current.hostAddress)) {
            is DispenserConfigValidation.Invalid -> _uiState.value = current.copy(errorMessage = validation.message, noticeMessage = null)
            is DispenserConfigValidation.Valid -> viewModelScope.launch {
                _uiState.value = _uiState.value.copy(isBusy = true, errorMessage = null, noticeMessage = null)
                try {
                    configRepository.save(
                        DispenserConfigEntity(deviceName = validation.deviceName, hostAddress = validation.hostAddress)
                    )
                    _uiState.value = _uiState.value.copy(
                        isBusy = false,
                        status = DispenserConnectionStatus.DISCONNECTED,
                        noticeMessage = "Configuración local guardada. No se ha conectado ningún dispositivo."
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    _uiState.value = _uiState.value.copy(
                        isBusy = false,
                        status = DispenserConnectionStatus.ERROR,
                        errorMessage = "No se pudo guardar la configuración local. Inténtalo de nuevo.",
                        noticeMessage = null
                    )
                }
            }
        }
    }

    fun searchDevices() {
        if (_uiState.value.isBusy || _uiState.value.isLoading) return
        _uiState.value = _uiState.value.copy(
            isBusy = true,
            status = DispenserConnectionStatus.SEARCHING,
            candidates = emptyList(),
            errorMessage = null,
            noticeMessage = null
        )
        viewModelScope.launch {
            try {
                val candidates = connectionRepository.discover()
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    status = statusWithoutSession(),
                    candidates = candidates,
                    noticeMessage = if (candidates.isEmpty()) "No se encontraron dispositivos." else "Selecciona un dispositivo para revisar sus datos."
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                showTransportError(failure)
            }
        }
    }

    /** Called only after the adult authorization dialog has been accepted. */
    fun connect(authorizedByAdult: Boolean) {
        val current = _uiState.value
        if (current.isBusy) return
        if (!authorizedByAdult) {
            _uiState.value = current.copy(errorMessage = "La vinculación requiere autorización de un adulto.", noticeMessage = null)
            return
        }
        val config = current.config
        if (config == null) {
            _uiState.value = current.copy(errorMessage = "Guarda primero los datos no sensibles del dispositivo.", noticeMessage = null)
            return
        }
        _uiState.value = current.copy(
            isBusy = true,
            status = DispenserConnectionStatus.CONNECTING,
            errorMessage = null,
            noticeMessage = null
        )
        viewModelScope.launch {
            try {
                val authenticatedSession = connectionRepository.connect(config)
                session = authenticatedSession
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    status = DispenserConnectionStatus.CONNECTED,
                    errorMessage = null,
                    noticeMessage = "El dispositivo respondió con una sesión autenticada."
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                session = null
                showTransportError(failure)
            }
        }
    }

    fun checkConnection() {
        val current = _uiState.value
        if (current.isBusy || current.isLoading) return
        val activeSession = session
        if (activeSession == null) {
            _uiState.value = current.copy(
                status = statusWithoutSession(),
                errorMessage = null,
                noticeMessage = "No hay una sesión autenticada para comprobar con el dispositivo."
            )
            return
        }
        _uiState.value = current.copy(isBusy = true, errorMessage = null, noticeMessage = null)
        viewModelScope.launch {
            try {
                val checkedSession = connectionRepository.checkConnection(activeSession)
                if (checkedSession == null) {
                    session = null
                    _uiState.value = _uiState.value.copy(
                        isBusy = false,
                        status = DispenserConnectionStatus.DISCONNECTED,
                        noticeMessage = "No se recibió una respuesta autenticada del dispositivo."
                    )
                } else {
                    session = checkedSession
                    _uiState.value = _uiState.value.copy(
                        isBusy = false,
                        status = DispenserConnectionStatus.CONNECTED,
                        noticeMessage = "Conexión comprobada con respuesta autenticada."
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                session = null
                showTransportError(failure)
            }
        }
    }

    /** Removes local pairing details even when the device is unreachable. */
    fun unlink() {
        val current = _uiState.value
        if (current.isBusy || current.config == null) return
        val activeSession = session
        _uiState.value = current.copy(isBusy = true, errorMessage = null, noticeMessage = null)
        viewModelScope.launch {
            var disconnectError: Exception? = null
            try {
                if (activeSession != null) connectionRepository.disconnect(activeSession)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                disconnectError = failure
            }
            try {
                configRepository.delete()
                session = null
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    status = if (disconnectError == null) DispenserConnectionStatus.NOT_CONFIGURED else DispenserConnectionStatus.ERROR,
                    errorMessage = disconnectError?.let { "Se quitó la configuración local, pero no se pudo confirmar el cierre de la sesión del dispositivo." },
                    noticeMessage = if (disconnectError == null) "Configuración local eliminada." else null
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    status = DispenserConnectionStatus.ERROR,
                    errorMessage = "No se pudo quitar la configuración local.",
                    noticeMessage = null
                )
            }
        }
    }

    private fun observeConfig() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            configRepository.observeConfig()
                .catch {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        status = DispenserConnectionStatus.ERROR,
                        errorMessage = "No se pudo cargar la configuración del dispensador."
                    )
                }
                .collect { config ->
                    val existing = _uiState.value
                    _uiState.value = existing.copy(
                        isLoading = false,
                        config = config,
                        deviceName = config?.deviceName.orEmpty(),
                        hostAddress = config?.hostAddress.orEmpty(),
                        status = when {
                            existing.isBusy -> existing.status
                            existing.status == DispenserConnectionStatus.SEARCHING || existing.status == DispenserConnectionStatus.CONNECTING -> existing.status
                            session != null -> DispenserConnectionStatus.CONNECTED
                            config == null && existing.status == DispenserConnectionStatus.ERROR && existing.errorMessage != null -> DispenserConnectionStatus.ERROR
                            config == null -> DispenserConnectionStatus.NOT_CONFIGURED
                            else -> DispenserConnectionStatus.DISCONNECTED
                        }
                    )
                }
        }
    }

    private fun showTransportError(failure: Exception) {
        _uiState.value = _uiState.value.copy(
            isBusy = false,
            status = DispenserConnectionStatus.ERROR,
            errorMessage = failure.message?.takeIf(String::isNotBlank) ?: "No se pudo comunicar con el dispositivo.",
            noticeMessage = null
        )
    }

    private fun statusWithoutSession() = if (_uiState.value.config == null) {
        DispenserConnectionStatus.NOT_CONFIGURED
    } else {
        DispenserConnectionStatus.DISCONNECTED
    }

    private inline fun updateDraft(transform: DispenserUiState.() -> DispenserUiState) {
        val current = _uiState.value
        if (!current.isBusy && session == null) _uiState.value = current.transform()
    }
}
