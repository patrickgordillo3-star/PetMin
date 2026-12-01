package com.tecsup.petmin.data.esp32

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** Wait for live telemetry without publishing or retaining any physical command. */
internal suspend fun MqttRepository.awaitControlReadiness(now: () -> Long) {
    if (!state.value.brokerConnected && !state.value.sessionStarted) restore()
    if (!state.value.canControl(now()) && state.value.sessionStarted) {
        withTimeoutOrNull(35_000) {
            state.first { device ->
                device.canControl(now()) || !device.sessionStarted ||
                    (device.brokerConnected && device.subscriptionsReady && device.availability == "online" &&
                        device.lastReceivedAt?.let { now() - it in 0..65_000 } == true && !device.servoEnabled)
            }
        }
    }
}
