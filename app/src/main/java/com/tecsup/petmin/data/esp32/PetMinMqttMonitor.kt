package com.tecsup.petmin.data.esp32

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.eclipse.paho.client.mqttv3.*
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONObject
import java.util.UUID
import com.tecsup.petmin.data.VisualPortion

data class PetMinMqttState(
    val brokerConnected: Boolean = false,
    val sessionStarted: Boolean = false,
    val subscriptionsReady: Boolean = false,
    val availability: String = "Desconocida",
    val wifiRssi: Int? = null,
    val uptimeSeconds: Long? = null,
    val lastReceivedAt: Long? = null,
    val servoEnabled: Boolean = false,
    val deviceSession: String? = null,
    val error: String? = null,
    val supportsTimedOpen: Boolean = false,
    val maxOpenMs: Int? = null,
    val supportsScheduledFeeding: Boolean = false,
    val scheduleVersion: String? = null,
    val lastAutoAt: Long? = null,
    val lastAutoStatus: String? = null,
    val supportsChallengeFeeding: Boolean = false
) {
    fun withoutFreshTelemetry(message: String): PetMinMqttState = copy(lastReceivedAt = null, servoEnabled = false,
        deviceSession = null, supportsTimedOpen = false, maxOpenMs = null, supportsScheduledFeeding = false, supportsChallengeFeeding = false, error = message)

    fun expire(now: Long): PetMinMqttState = if (lastReceivedAt?.let { now - it !in 0..65_000 } == true)
        withoutFreshTelemetry("No hay telemetría reciente del ESP32. Espera una nueva confirmación.") else this

    fun canControl(now: Long): Boolean = brokerConnected && subscriptionsReady && availability == "online" &&
            servoEnabled && !deviceSession.isNullOrBlank() &&
            lastReceivedAt?.let { now - it in 0..65_000 } == true

    fun canControlPortion(now: Long): Boolean = canControl(now) && supportsTimedOpen && maxOpenMs?.let { it in 1..3_000 } == true
}

interface MqttRepository {
    val state: StateFlow<PetMinMqttState>
    val acknowledgement: StateFlow<ServoAcknowledgement?>
    suspend fun restore() = Unit
    suspend fun connect(password: String)
    suspend fun command(id: String, action: String)
    suspend fun openPortion(id: String, level: Int): Unit =
        throw UnsupportedOperationException("El transporte no soporta porciones visuales.")
    suspend fun configureSchedules(id: String, plan: AutomaticFeedingPlan): Unit =
        throw UnsupportedOperationException("Actualiza el firmware para programar horarios.")
    suspend fun completeMeal(id: String, scheduleId: Long, scheduledAt: Long, version: String): Unit =
        throw UnsupportedOperationException("Actualiza el firmware para abrir por reto sin duplicar la comida.")
    suspend fun disconnect()
    suspend fun close() = disconnect()
}

data class ServoAcknowledgement(val id: String, val action: String, val applied: Boolean)

class PetMinMqttMonitor(private val credentials: MqttCredentialStore? = null) : MqttRepository {
    private val connectionMutex = Mutex()
    private val monitoringScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var watchdog: Job? = null
    private val base = "petmin/v1/devices/esp32-001"
    @Volatile private var client: MqttAsyncClient? = null
    private val _state = MutableStateFlow(PetMinMqttState())
    override val state = _state.asStateFlow()
    private val _acknowledgement = MutableStateFlow<ServoAcknowledgement?>(null)
    override val acknowledgement = _acknowledgement.asStateFlow()

    override suspend fun restore(): Unit = withContext(Dispatchers.IO) {
        connectionMutex.withLock {
            if (client == null) {
                val pwd = credentials?.read() ?: "petmin-6"
                connectLocked(pwd)
            }
        }
    }

    override suspend fun connect(password: String): Unit = withContext(Dispatchers.IO) {
        connectionMutex.withLock { connectLocked(password) }
    }

    private fun connectLocked(password: String) {
        require(password.isNotBlank()) { "Introduce la contraseña MQTT de Android" }
        check(client == null) { "La sesión MQTT ya está iniciada" }
        val mqtt = MqttAsyncClient("ssl://petmin-iot.duckdns.org:8883",
            "petmin-android-${UUID.randomUUID()}", MemoryPersistence())
        client = mqtt
        watchdog?.cancel()
        watchdog = monitoringScope.launch {
            while (isActive && client === mqtt) {
                delay(5_000)
                if (client === mqtt) _state.update { it.expire(System.currentTimeMillis()) }
            }
        }
        _state.update { it.copy(sessionStarted = true, error = null) }
        mqtt.setCallback(object : MqttCallbackExtended {
            override fun connectComplete(reconnect: Boolean, serverURI: String) {
                if (client !== mqtt) return
                _state.update { it.copy(brokerConnected = true, subscriptionsReady = false, availability = "Sin confirmar",
                    lastReceivedAt = null, servoEnabled = false, deviceSession = null, error = null,
                    supportsTimedOpen = false, maxOpenMs = null, supportsScheduledFeeding = false, supportsChallengeFeeding = false, scheduleVersion = null, lastAutoAt = null, lastAutoStatus = null) }
                try {
                    val topics = listOf("$base/availability", "$base/state", "$base/ack")
                    mqtt.subscribe(topics.toTypedArray(),
                        intArrayOf(1, 1, 1), null, object : IMqttActionListener {
                            override fun onSuccess(token: IMqttToken?) {
                                if (client !== mqtt) return
                                val error = MqttDiagnostics.subscriptionError(topics, token?.grantedQos)
                                _state.update { it.copy(subscriptionsReady = error == null, error = error) }
                            }
                            override fun onFailure(token: IMqttToken?, exception: Throwable?) {
                                if (client !== mqtt) return
                                _state.update { it.copy(error = "No se pudo suscribir a MQTT. Desconecta y reintenta.") }
                            }
                        })
                } catch (_: MqttException) {
                    _state.update { it.copy(error = "No se pudo suscribir a MQTT") }
                }
            }
            override fun connectionLost(cause: Throwable?) {
                if (client !== mqtt) return
                _state.update { it.copy(brokerConnected = false, subscriptionsReady = false, availability = "Sin confirmar",
                    lastReceivedAt = null, servoEnabled = false, deviceSession = null, supportsTimedOpen = false, maxOpenMs = null, supportsScheduledFeeding = false, scheduleVersion = null, lastAutoAt = null, lastAutoStatus = null,
                    error = "Conexión perdida. Reconectando automáticamente…") }
            }
            override fun messageArrived(topic: String, message: MqttMessage) {
                if (client !== mqtt) return
                if (topic == "$base/availability") {
                    _state.update { it.copy(availability = message.toString(),
                        lastReceivedAt = if (message.toString() == "online") it.lastReceivedAt else null) }
                    return
                }
                if ((topic != "$base/state" && topic != "$base/ack") || message.isRetained) return
                try {
                    val json = JSONObject(message.toString())
                    if (json.opt("deviceId") != "esp32-001") return
                    val values = MqttTelemetry.fields.associateWith { json.opt(it) }
                    if (topic == "$base/state") {
                        _state.update { MqttTelemetry.state(values, it, System.currentTimeMillis()) }
                    } else {
                        MqttTelemetry.acknowledgement(values, state.value.deviceSession)?.let { _acknowledgement.value = it }
                    }
                } catch (_: Exception) {
                    _state.update { if (topic == "$base/state") it.withoutFreshTelemetry("Telemetría MQTT inválida. No se habilitó el control.")
                    else it.copy(error = "Confirmación MQTT inválida") }
                }
            }

            override fun deliveryComplete(token: IMqttDeliveryToken?) = Unit
        })
        val options = MqttConnectOptions().apply {
            userName = "petmin-app-test-001"
            this.password = password.toCharArray()
            isAutomaticReconnect = true
            isCleanSession = true
            isHttpsHostnameVerificationEnabled = true
            connectionTimeout = 15
            keepAliveInterval = 30
        }
        try {
            mqtt.connect(options).waitForCompletion(20_000)
            if (client !== mqtt) throw CancellationException("La conexión fue cerrada.")
            try { credentials?.save(password) } catch (_: Exception) {
                _state.update { it.copy(error = "Conectado, pero no se pudo recordar la credencial de forma segura") }
            }
        } catch (e: Exception) {
            if (client === mqtt) {
                client = null
                watchdog?.cancel()
                _state.value = PetMinMqttState(error = MqttDiagnostics.connectionError(e))
            }
            runCatching { mqtt.close(true) }
            throw e
        }
    }

    override suspend fun command(id: String, action: String): Unit = publishCommand(id, action, null)

    override suspend fun openPortion(id: String, level: Int) {
        val device = state.value
        check(device.canControlPortion(System.currentTimeMillis())) { "El ESP32 no confirmó soporte para porciones visuales. Actualiza el firmware y espera su telemetría." }
        publishCommand(id, "open", VisualPortion.durationMillis(level, checkNotNull(device.maxOpenMs)))
    }

    override suspend fun configureSchedules(id: String, plan: AutomaticFeedingPlan): Unit = withContext(Dispatchers.IO) {
        val device = state.value
        check(device.canControlPortion(System.currentTimeMillis()) && device.supportsScheduledFeeding) { "ESP32 sin capacidad de programación confirmada." }
        val rules = org.json.JSONArray()
        plan.rules.forEach { rule -> rules.put(JSONObject().put("id", rule.id).put("minute", rule.minute)
            .put("days", rule.days).put("firstDay", rule.firstDay).put("lastDay", rule.lastDay).put("durationMs", rule.durationMs).put("leadMinutes", rule.leadMinutes)) }
        val command = JSONObject().put("id", id).put("action", "configureSchedule")
            .put("sessionId", device.deviceSession).put("expiresAt", System.currentTimeMillis() / 1000 + 10)
            .put("version", plan.version).put("offsetSeconds", plan.offsetSeconds).put("rules", rules)
        checkNotNull(client).publish("$base/command", command.toString().toByteArray(Charsets.UTF_8), 0, false).waitForCompletion(5_000)
    }

    override suspend fun completeMeal(id: String, scheduleId: Long, scheduledAt: Long, version: String): Unit = withContext(Dispatchers.IO) {
        val device = state.value
        check(device.canControlPortion(System.currentTimeMillis()) && device.supportsChallengeFeeding && device.scheduleVersion == version) {
            "El ESP32 debe confirmar el firmware y el plan de esta comida."
        }
        require(scheduleId > 0 && scheduledAt > 0 && scheduledAt % 1000 == 0L)
        val command = JSONObject().put("id", id).put("action", "completeMeal")
            .put("sessionId", device.deviceSession).put("expiresAt", System.currentTimeMillis() / 1000 + 10)
            .put("scheduleId", scheduleId).put("scheduledAt", scheduledAt / 1000).put("version", version)
        checkNotNull(client).publish("$base/command", command.toString().toByteArray(Charsets.UTF_8), 0, false).waitForCompletion(5_000)
    }

    private suspend fun publishCommand(id: String, action: String, openDurationMs: Int?): Unit = withContext(Dispatchers.IO) {
        require(action == "open" || action == "close")
        check(state.value.canControl(System.currentTimeMillis())) { "ESP32 sin confirmación reciente o servo deshabilitado" }
        if (openDurationMs != null) {
            check(state.value.canControlPortion(System.currentTimeMillis()) && openDurationMs <= checkNotNull(state.value.maxOpenMs))
        }
        val mqtt = checkNotNull(client)
        val json = JSONObject().put("id", id).put("action", action)
            .put("sessionId", state.value.deviceSession)
            .put("expiresAt", System.currentTimeMillis() / 1000 + 10)
        openDurationMs?.let { json.put("openDurationMs", it) }
        // Nunca retener ni reenviar automáticamente una orden física.
        mqtt.publish("$base/command", json.toString().toByteArray(Charsets.UTF_8), 0, false)
            .waitForCompletion(5_000)
    }

    override suspend fun disconnect(): Unit = withContext(Dispatchers.IO) {
        try { credentials?.clear() } finally { close() }
    }

    override suspend fun close(): Unit = withContext(Dispatchers.IO) {
        val mqtt = client
        client = null
        watchdog?.cancel()
        watchdog = null
        _state.value = PetMinMqttState()
        _acknowledgement.value = null
        if (mqtt != null) {
            runCatching { mqtt.disconnectForcibly(1_000, 1_000) }
            runCatching { mqtt.close(true) }
        }
    }
}