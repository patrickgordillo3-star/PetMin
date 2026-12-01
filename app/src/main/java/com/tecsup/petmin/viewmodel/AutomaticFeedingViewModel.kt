package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.esp32.AutomaticFeedingPlan
import com.tecsup.petmin.data.esp32.MqttRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import java.util.TimeZone

data class AutomaticFeedingUiState(val confirmed: Boolean = false, val canSync: Boolean = false,
    val message: String = "Horarios aún sin confirmar en el ESP32. Guardarlos en la app no confirma su programación en la placa.")

class AutomaticFeedingViewModel(
    private val schedules: Flow<List<FeedingScheduleEntity>>, private val mqtt: MqttRepository,
    private val zoneProvider: () -> TimeZone = { TimeZone.getDefault() }
) : ViewModel() {
    private val _state = MutableStateFlow(AutomaticFeedingUiState())
    val state = _state.asStateFlow()

    private var syncJob: Job? = null
    private var lastSaved: List<FeedingScheduleEntity>? = null
    private var pendingLocalChange = false

    init { observeSchedules() }

    /** Explicit adult action: connecting alone must never overwrite another installation's plan. */
    fun requestSync() {
        pendingLocalChange = true
        observeSchedules()
    }

    private fun observeSchedules() {
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            try {
                flow { emitAll(combine(schedules, mqtt.state) { saved, device -> saved to device }) }
                    .distinctUntilChangedBy { (saved, device) -> listOf(saved, device.deviceSession, device.scheduleVersion,
                        device.canControlPortion(System.currentTimeMillis()), device.supportsScheduledFeeding, device.supportsChallengeFeeding, device.maxOpenMs, zoneProvider().id) }
                    .collectLatest { (saved, device) ->
                    if (lastSaved != null && lastSaved != saved) pendingLocalChange = true
                    lastSaved = saved
                    if (!device.canControlPortion(System.currentTimeMillis()) || !device.supportsScheduledFeeding) {
                        _state.value = AutomaticFeedingUiState(message = "Programación sin confirmación actual: conecta el ESP32 con firmware de horarios automáticos. Los cambios pendientes no cancelan el plan que la placa ya tenga guardado.")
                        return@collectLatest
                    }
                    try {
                        val plan = AutomaticFeedingPlan.from(saved, checkNotNull(device.maxOpenMs), zoneProvider())
                        if (device.scheduleVersion == plan.version) {
                            pendingLocalChange = false
                            _state.value = AutomaticFeedingUiState(confirmed = true, message = if (device.supportsChallengeFeeding) "El ESP32 confirmó el plan: puede abrir por reto completado o a la hora programada, sin repetir esta comida. No confirma alimento entregado." else "El horario está confirmado. Actualiza el firmware para habilitar también la apertura por reto sin duplicados.")
                            return@collectLatest
                        }
                        if (!pendingLocalChange) {
                            _state.value = AutomaticFeedingUiState(canSync = true, message = "El plan local no coincide con el del ESP32. Un adulto debe confirmar su sincronización; conectar la app no reemplaza los horarios guardados en la placa.")
                            return@collectLatest
                        }
                        _state.value = AutomaticFeedingUiState(message = "Enviando horarios al ESP32… Los cambios aún no están confirmados.")
                        val id = UUID.randomUUID().toString()
                        mqtt.configureSchedules(id, plan)
                        val ack = withTimeoutOrNull(10_000) {
                            mqtt.acknowledgement.first { it?.id == id && it.action == "configureSchedule" }
                        }
                        _state.value = when {
                            ack?.applied == true -> {
                                pendingLocalChange = false
                                AutomaticFeedingUiState(confirmed = true, message = if (device.supportsChallengeFeeding) "El ESP32 confirmó el plan: reto completado y horario comparten una única apertura por comida." else "El horario está confirmado. Actualiza el firmware para habilitar también la apertura por reto sin duplicados.")
                            }
                            ack == null -> AutomaticFeedingUiState(canSync = true, message = "No llegó confirmación del plan. La placa podría conservar un plan anterior; compruébalo antes de confiar en los cambios.")
                            else -> AutomaticFeedingUiState(canSync = true, message = "El ESP32 rechazó el plan. El plan anterior puede seguir activo; revisa horarios y porciones.")
                        }
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) {
                        _state.value = AutomaticFeedingUiState(canSync = true, message = "Cambios sin confirmar: ${e.message ?: "no se pudo programar el ESP32"}. El plan anterior puede seguir activo.")
                    }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                _state.value = AutomaticFeedingUiState(canSync = true, message = "No se pudieron consultar los horarios guardados. No se envió un plan vacío al ESP32. Reintenta la sincronización cuando se recupere el almacenamiento.")
            }
        }
    }

    companion object {
        fun factory(schedules: Flow<List<FeedingScheduleEntity>>, mqtt: MqttRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = AutomaticFeedingViewModel(schedules, mqtt) as T
        }
    }
}
