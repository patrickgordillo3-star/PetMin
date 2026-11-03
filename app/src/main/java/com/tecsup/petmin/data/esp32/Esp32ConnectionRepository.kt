package com.tecsup.petmin.data.esp32

import com.tecsup.petmin.data.dispenser.DispenserConfigEntity

class Esp32ConnectionRepository(private val transport: Esp32Transport) {
    suspend fun discover(): List<Esp32DeviceCandidate> = transport.discover()

    suspend fun connect(config: DispenserConfigEntity): Esp32DeviceSession =
        transport.connect(config).also(::requireAuthenticatedSession)

    suspend fun checkConnection(session: Esp32DeviceSession): Esp32DeviceSession? =
        transport.checkConnection(session)?.also {
            requireAuthenticatedSession(it)
            check(it.deviceId == session.deviceId) { "La respuesta pertenece a un dispositivo distinto." }
        }

    suspend fun disconnect(session: Esp32DeviceSession) = transport.disconnect(session)

    private fun requireAuthenticatedSession(session: Esp32DeviceSession) {
        check(session.authenticated && session.deviceId.isNotBlank()) {
            "El dispositivo no presentó una respuesta autenticada válida."
        }
    }
}
