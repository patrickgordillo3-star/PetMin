package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.esp32.AutomaticFeedingPlan
import com.tecsup.petmin.data.esp32.MqttRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

data class AutomaticFeedingUiState(val confirmed: Boolean = false,
    val message: String = "Horarios aún sin confirmar en el ESP32. Guardarlos en la app no confirma su programación en la placa.")

class AutomaticFeedingViewModel(schedules: Flow<List<FeedingScheduleEntity>>, private val mqtt: MqttRepository) : ViewModel() {
    private val _state = MutableStateFlow(AutomaticFeedingUiState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(schedules, mqtt.state) { saved, device -> saved to device }.collectLatest { (saved, device) ->
                if (!device.canControlPortion(System.currentTimeMillis()) || !device.supportsScheduledFeeding) {
                    _state.value = AutomaticFeedingUiState(message = "Programación sin confirmación actual: conecta el ESP32 con firmware de horarios automáticos. Los cambios pendientes no cancelan el plan que la placa ya tenga guardado.")
                    return@collectLatest
                }
                try {
                    val plan = AutomaticFeedingPlan.from(saved, checkNotNull(device.maxOpenMs))
                    if (device.scheduleVersion == plan.version) {
                        _state.value = AutomaticFeedingUiState(true, "El ESP32 confirmó los horarios guardados. Abrirá a la hora de cada comida, independientemente del reto. No confirma alimento entregado.")
                        return@collectLatest
                    }
                    _state.value = AutomaticFeedingUiState(message = "Enviando horarios al ESP32… Los cambios aún no están confirmados.")
                    val id = UUID.randomUUID().toString()
                    mqtt.configureSchedules(id, plan)
                    val ack = withTimeoutOrNull(10_000) {
                        mqtt.acknowledgement.first { it?.id == id && it.action == "configureSchedule" }
                    }
                    _state.value = when {
                        ack?.applied == true -> AutomaticFeedingUiState(true, "El ESP32 confirmó la programación automática. La apertura conserva la hora de cada comida y la porción elegida; no depende de completar el reto.")
                        ack == null -> AutomaticFeedingUiState(message = "No llegó confirmación del plan. La placa podría conservar un plan anterior; compruébalo antes de confiar en los cambios.")
                        else -> AutomaticFeedingUiState(message = "El ESP32 rechazó el plan. El plan anterior puede seguir activo; revisa horarios y porciones.")
                    }
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) {
                    _state.value = AutomaticFeedingUiState(message = "Cambios sin confirmar: ${e.message ?: "no se pudo programar el ESP32"}. El plan anterior puede seguir activo.")
                }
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
