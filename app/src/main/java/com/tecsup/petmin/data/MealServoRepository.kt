package com.tecsup.petmin.data

import com.tecsup.petmin.data.esp32.MqttRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

/** El cuestionario fijo habilita una comida; Ollama nunca accede a este servicio. */
class MealServoRepository(
    private val commands: MealServoDao,
    private val occurrences: FeedingOccurrenceDao,
    private val schedules: FeedingScheduleDao,
    private val mqtt: MqttRepository,
    private val now: () -> Long = System::currentTimeMillis
) {
    suspend fun openForCompletedMission(id: String): String {
        val mission = occurrences.get(id) ?: return "No se encontró la misión guardada. No se envió ninguna orden."
        if (!MealMissionPolicy.isEligible(mission, schedules.observeSchedules().first(), now()))
            return "Esta comida ya no está vigente, cambió o está pausada. No se envió ninguna orden."
        if (!mqtt.state.value.canControl(now()))
            return "Misión completada, pero el ESP32 no está disponible. No se envió la apertura; revisa la alimentación de tu mascota."
        if (mission.portionLevel != null && (!VisualPortion.isValid(mission.portionLevel) || !mqtt.state.value.canControlPortion(now())))
            return "El ESP32 no confirmó soporte para esta porción visual. Actualiza el firmware; no se envió ninguna apertura."
        if (commands.claim(id, now()) != 1)
            return "Esta comida ya tiene un intento de apertura registrado. No se repetirá la orden."
        val commandId = UUID.nameUUIDFromBytes("petmin-meal:$id".toByteArray(Charsets.UTF_8)).toString()
        var status = "SERVO_UNKNOWN"
        val message = try {
            // Volver a comprobar la rutina tras reservar, sin reintentar operaciones físicas.
            if (!MealMissionPolicy.isEligible(mission, schedules.observeSchedules().first(), now())) {
                status = "SERVO_NOT_SENT"
                "La rutina cambió. No se envió la apertura."
            } else {
                if (mission.portionLevel != null) mqtt.openPortion(commandId, mission.portionLevel)
                else mqtt.command(commandId, "open")
                val ack = withTimeoutOrNull(10_000) {
                    mqtt.acknowledgement.first { it?.id == commandId && it.action == "open" }
                }
                when {
                    ack == null -> "Sin confirmación del ESP32. Resultado desconocido; no se repetirá la orden."
                    ack.applied -> {
                        status = "SERVO_APPLIED"
                        "El ESP32 confirmó la orden de apertura. El firmware realiza el cierre automático. No se midió alimento entregado."
                    }
                    else -> {
                        status = "SERVO_REJECTED"
                        "El ESP32 rechazó la apertura. No se repetirá la orden."
                    }
                }
            }
        } catch (e: CancellationException) {
            // SERVO_REQUESTED queda reservado incluso si el proceso/coroutine se interrumpe.
            throw e
        } catch (_: Exception) {
            "No se pudo confirmar la apertura. Resultado desconocido; no se repetirá la orden."
        }
        commands.finish(id, status, now())
        return message
    }
}
