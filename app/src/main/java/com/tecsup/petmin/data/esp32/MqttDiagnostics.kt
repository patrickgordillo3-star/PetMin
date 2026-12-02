package com.tecsup.petmin.data.esp32

import org.eclipse.paho.client.mqttv3.MqttException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/** Mensajes útiles sin exponer contraseñas ni detalles de excepciones externas. */
object MqttDiagnostics {
    fun mealRejection(reason: String?): String = "El ESP32 rechazó la apertura. " + when (reason) {
        "plan_mismatch", "meal_not_found" -> "La comida no coincide con el plan de la placa. Revisa la sincronización de horarios en Comidas."
        "outside_window" -> "La hora está fuera del período permitido o la comida se programó cuando su hora ya había pasado. Para una comida nueva, elige una hora futura y comprueba su sincronización."
        "previous_attempt" -> "Esta comida ya tiene un intento registrado en la placa. Revisa su estado antes de alimentar a tu mascota."
        "storage_error" -> "La placa no pudo guardar con seguridad el registro de apertura. Revisa el ESP32 antes de continuar."
        "clock_invalid" -> "El reloj de la placa no es válido. Revisa su conexión y sincronización horaria."
        "servo_disabled" -> "La placa informa que el servo está deshabilitado. Revisa su configuración."
        "servo_busy" -> "El servo todavía estaba atendiendo otra apertura. Revisa el estado de ambas comidas."
        else -> "No se repetirá la orden. Revisa la conexión y el estado de esta comida."
    }

    fun mealUnavailable(state: PetMinMqttState, now: Long, completedMessage: String = "Misión guardada"): String {
        val reason = when {
            !state.sessionStarted && !state.brokerConnected -> "Conecta MQTT en Configuración con la contraseña de Android del servidor actual."
            !state.brokerConnected -> "La app sigue sin conexión al servidor MQTT. Revisa Internet y la conexión en Configuración."
            !state.subscriptionsReady -> "El servidor no confirmó las suscripciones MQTT. Un adulto debe revisar los permisos del usuario de Android."
            state.availability != "online" -> "La placa no confirmó que esté conectada. Revisa su alimentación, su Wi-Fi y su acceso MQTT al servidor actual."
            state.lastReceivedAt?.let { now - it in 0..65_000 } != true || state.deviceSession.isNullOrBlank() ->
                "No llegó telemetría reciente de la placa. Espera su conexión y vuelve a intentarlo."
            !state.servoEnabled -> "La placa informa que el servo está deshabilitado. Un adulto debe revisar su configuración."
            else -> "No se pudo confirmar que la placa esté lista. Revisa su estado en Configuración."
        }
        return "$completedMessage, pero el ESP32 no está disponible. No se envió la apertura. $reason"
    }

    fun connectionError(error: Throwable): String {
        val causes = generateSequence(error) { it.cause }.take(10).toList()
        val codes = causes.filterIsInstance<MqttException>().map { it.reasonCode }
        val code = codes.firstOrNull { it == MqttException.REASON_CODE_FAILED_AUTHENTICATION.toInt() ||
            it == MqttException.REASON_CODE_NOT_AUTHORIZED.toInt() } ?: codes.firstOrNull()
        return when {
            code == MqttException.REASON_CODE_FAILED_AUTHENTICATION.toInt() ||
                code == MqttException.REASON_CODE_NOT_AUTHORIZED.toInt() ->
                "El broker rechazó el acceso de petmin-app-test-001. Revisa su contraseña MQTT y los permisos del usuario."
            causes.any { it is UnknownHostException } ->
                "No se pudo resolver petmin-iot.duckdns.org. Revisa Internet y DNS."
            causes.any { it is SSLException } ->
                "No se pudo validar la conexión TLS. Revisa la fecha del teléfono y el certificado del broker."
            causes.any { it is SocketTimeoutException } || code == MqttException.REASON_CODE_CLIENT_TIMEOUT.toInt() ->
                "El broker no respondió a tiempo. Revisa la red y el acceso al puerto 8883."
            causes.any { it is ConnectException } || code == MqttException.REASON_CODE_BROKER_UNAVAILABLE.toInt() ->
                "No se pudo alcanzar el broker por el puerto 8883. Revisa el servidor y la red."
            else -> "No se pudo conectar al broker MQTT" + (code?.let { " (código $it)" } ?: "") + "."
        }
    }

    fun subscriptionError(topics: List<String>, grantedQos: IntArray?): String? {
        if (grantedQos == null || grantedQos.size != topics.size)
            return "El broker no confirmó todas las suscripciones. Desconecta y vuelve a conectar MQTT."
        val rejected = topics.filterIndexed { index, _ -> grantedQos[index] !in 0..2 }
        return rejected.takeIf { it.isNotEmpty() }?.let {
            "El broker rechazó la suscripción a ${it.joinToString()}. Revisa sus permisos ACL."
        }
    }
}
