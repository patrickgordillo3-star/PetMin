package com.tecsup.petmin.data.esp32

import com.tecsup.petmin.data.dispenser.DispenserConfigEntity

/**
 * Protocol boundary for local ESP32 communication. A production implementation may report a
 * session only after validating a real device response and its authentication proof.
 * This interface intentionally does not prescribe HTTP, MQTT, BLE, messages, or motor commands.
 */
interface Esp32Transport {
    suspend fun discover(): List<Esp32DeviceCandidate>
    suspend fun connect(config: DispenserConfigEntity): Esp32DeviceSession
    suspend fun checkConnection(session: Esp32DeviceSession): Esp32DeviceSession?
    suspend fun disconnect(session: Esp32DeviceSession)
}

data class Esp32DeviceCandidate(val deviceName: String, val hostAddress: String)

/** Created by a transport only after a valid, authenticated response from the device. */
data class Esp32DeviceSession(val deviceId: String, val authenticated: Boolean)

class Esp32TransportUnavailableException(message: String) : Exception(message)

/** Production placeholder: no protocol or firmware is available to perform real I/O yet. */
class UnavailableEsp32Transport : Esp32Transport {
    override suspend fun discover(): List<Esp32DeviceCandidate> = unavailable()
    override suspend fun connect(config: DispenserConfigEntity): Esp32DeviceSession = unavailable()
    override suspend fun checkConnection(session: Esp32DeviceSession): Esp32DeviceSession? = unavailable()
    override suspend fun disconnect(session: Esp32DeviceSession) { unavailable<Unit>() }

    private fun <T> unavailable(): T = throw Esp32TransportUnavailableException(
        "La comunicación con el ESP32 aún no está disponible: falta definir el firmware, el protocolo y la autenticación."
    )
}
