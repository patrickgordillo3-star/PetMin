package com.tecsup.petmin.data

import com.tecsup.petmin.data.esp32.AutomaticFeedingPlan
import com.tecsup.petmin.data.esp32.MqttDiagnostics
import com.tecsup.petmin.data.esp32.MqttRepository
import com.tecsup.petmin.data.esp32.awaitControlReadiness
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
    private val freeQuizClaims: FreeQuizOpeningClaims? = null,
    private val zoneProvider: () -> java.util.TimeZone = { java.util.TimeZone.getDefault() },
    private val now: () -> Long = System::currentTimeMillis,
    private val onServoOutcome: (suspend (applied: Boolean, mealName: String, detail: String) -> Unit)? = null
) {
    suspend fun openForCompletedMission(id: String): String {
        val mission = occurrences.get(id) ?: return "No se encontró la misión guardada. No se envió ninguna orden."
        val allSchedules = schedules.observeSchedules().first()
        if (!MealMissionPolicy.isEligible(mission, allSchedules, now()))
            return "Esta comida ya no está vigente, cambió o está pausada. No se envió ninguna orden."
        if (mission.feedingStatus != "PLANNED")
            return "Esta comida ya tiene un intento de apertura registrado. No se repetirá la orden."
        val mealName = allSchedules.firstOrNull { it.id == mission.scheduleId }?.name ?: "Comida programada"

        run {
            try { mqtt.awaitControlReadiness(now) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                return "No se envió la apertura. ${MqttDiagnostics.connectionError(e)} Pide ayuda a un adulto en Configuración."
            }
        }
        if (!mqtt.state.value.canControl(now()))
            return MqttDiagnostics.mealUnavailable(mqtt.state.value, now())
        if (!MealMissionPolicy.isEligible(mission, schedules.observeSchedules().first(), now()))
            return "La comida dejó de estar vigente mientras se recuperaba la conexión. No se envió la apertura por reto. Revisa la alimentación con un adulto."
        val device = mqtt.state.value
        if (mission.portionLevel == null || !VisualPortion.isValid(mission.portionLevel))
            return "Esta comida no tiene una porción visual válida. Un adulto debe revisarla en Comidas. No se envió ninguna apertura."
        if (!device.canControlPortion(now()))
            return "El ESP32 no confirmó soporte para porciones temporizadas. Carga el firmware actualizado en la placa y espera su nueva telemetría. No se envió ninguna apertura."
        if (!device.supportsChallengeFeeding)
            return "El ESP32 no anuncia soporte para apertura por reto. Hay que cargar el firmware actualizado en la placa; instalar la app no actualiza el ESP32. La porción elegida se conserva. No se envió ninguna apertura."
        val plan = AutomaticFeedingPlan.from(schedules.observeSchedules().first(), checkNotNull(device.maxOpenMs), zoneProvider())
        if (device.scheduleVersion != plan.version)
            return "El plan de esta comida aún no está confirmado en el ESP32. Sincroniza los horarios; no se envió la apertura por reto."
        if (commands.claim(id, now()) != 1)
            return "Esta comida ya tiene un intento de apertura registrado. No se repetirá la orden."
        val commandId = UUID.nameUUIDFromBytes("petmin-meal:$id".toByteArray(Charsets.UTF_8)).toString()
        var status = "SERVO_UNKNOWN"
        val message = try {
            if (!MealMissionPolicy.isEligible(mission, schedules.observeSchedules().first(), now())) {
                status = "SERVO_NOT_SENT"
                "La rutina cambió. No se envió la apertura."
            } else {
                mqtt.completeMeal(commandId, mission.scheduleId, mission.scheduledAtEpochMillis, plan.version)
                val ack = withTimeoutOrNull(10_000) {
                    mqtt.acknowledgement.first { it?.id == commandId && it.action == "completeMeal" }
                }
                when {
                    ack == null -> {
                        runCatching { onServoOutcome?.invoke(false, mealName, "sin respuesta del ESP32") }
                        "Sin confirmación del ESP32. Resultado desconocido; no se repetirá la orden."
                    }
                    ack.applied -> {
                        status = "SERVO_APPLIED"
                        runCatching { onServoOutcome?.invoke(true, mealName, "confirmado") }
                        "El ESP32 confirmó la apertura de esta comida por reto o por horario. No la repetirá a la hora programada. No se midió alimento entregado."
                    }
                    else -> {
                        status = "SERVO_REJECTED"
                        runCatching { onServoOutcome?.invoke(false, mealName, "orden rechazada por el dispensador") }
                        "El ESP32 rechazó la apertura. No se repetirá la orden."
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            runCatching { onServoOutcome?.invoke(false, mealName, "error de comunicación") }
            "No se pudo confirmar la apertura. Resultado desconocido; no se repetirá la orden."
        }
        commands.finish(id, status, now())
        return message
    }

    data class FreeQuizOpeningResult(val message: String, val canRetry: Boolean)

    suspend fun openForCompletedFreeQuiz(quizId: String, portionLevel: Int?): FreeQuizOpeningResult {
        fun pending(message: String) = FreeQuizOpeningResult(message, true)
        if (portionLevel == null || !VisualPortion.isValid(portionLevel))
            return pending("¡Reto completado! Elige la porción visual y pulsa solicitar apertura.")
        val claims = freeQuizClaims ?: return pending("No se pudo preparar el registro de apertura. No se envió ninguna orden.")
        try { mqtt.awaitControlReadiness(now) }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { return pending("No se envió la apertura. ${MqttDiagnostics.connectionError(e)}") }
        if (!mqtt.state.value.canControl(now())) return pending(MqttDiagnostics.mealUnavailable(mqtt.state.value, now(), "Reto completado"))
        if (!mqtt.state.value.canControlPortion(now()))
            return pending("El ESP32 no confirmó soporte para porciones temporizadas. No se envió la apertura.")
        val reserved = try { claims.claim(quizId) }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { return pending("No se pudo guardar la reserva de apertura. No se envió ninguna orden.") }
        if (!reserved) return FreeQuizOpeningResult("Este reto ya tiene un intento de apertura. No se repetirá la orden.", false)
        val commandId = UUID.nameUUIDFromBytes("petmin-free-quiz:$quizId".toByteArray(Charsets.UTF_8)).toString()
        val notice = try {
            mqtt.openPortion(commandId, portionLevel)
            val ack = withTimeoutOrNull(10_000) {
                mqtt.acknowledgement.first { it?.id == commandId && it.action == "open" }
            }
            when {
                ack == null -> {
                    runCatching { onServoOutcome?.invoke(false, "Reto libre", "sin respuesta del ESP32") }
                    "Sin confirmación del ESP32. Resultado desconocido; no se repetirá la orden de este reto."
                }
                ack.applied -> {
                    runCatching { onServoOutcome?.invoke(true, "Reto libre", "confirmado") }
                    "El ESP32 confirmó la apertura del reto libre. El cierre es automático; no se midió alimento entregado."
                }
                else -> {
                    runCatching { onServoOutcome?.invoke(false, "Reto libre", "orden rechazada") }
                    "El ESP32 rechazó la apertura del reto libre. No se repetirá la orden."
                }
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) {
            runCatching { onServoOutcome?.invoke(false, "Reto libre", "error de comunicación") }
            "No se pudo confirmar la apertura del reto libre. Resultado desconocido; no se repetirá la orden."
        }
        return FreeQuizOpeningResult(notice, false)
    }
}