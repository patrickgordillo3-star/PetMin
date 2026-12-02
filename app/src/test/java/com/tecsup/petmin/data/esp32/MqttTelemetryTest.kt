package com.tecsup.petmin.data.esp32

import org.junit.Assert.*
import org.junit.Test

class MqttTelemetryTest {
    @Test fun rejectionReasonIsOptionalValidatedAndCannotTurnIntoASuccess() {
        val ack = mapOf("deviceId" to "esp32-001", "sessionId" to session,
            "id" to "12345678-1234-1234-1234-123456789012", "action" to "completeMeal", "status" to "rejected")
        val rejected = MqttTelemetry.acknowledgement(ack + ("reason" to "outside_window"), session)!!
        assertFalse(rejected.applied)
        assertEquals("outside_window", rejected.reason)
        assertNull(MqttTelemetry.acknowledgement(ack, session)!!.reason)
        assertNull(MqttTelemetry.acknowledgement(ack + ("reason" to "untrusted text"), session)!!.reason)
        assertNull(MqttTelemetry.acknowledgement(ack + mapOf("reason" to "outside_window", "status" to "applied"), session)!!.reason)
        assertNull(MqttTelemetry.acknowledgement(ack + ("reason" to "outside_window"), "another-session"))
    }
    private val session = "a".repeat(32)
    private val values = mapOf<String, Any?>("deviceId" to "esp32-001", "sessionId" to session, "wifiRssi" to -50,
        "uptimeSeconds" to 12, "servoEnabled" to true, "supportsTimedOpen" to true, "maxOpenMs" to 3000,
        "supportsScheduledFeeding" to true, "scheduleVersion" to "")
    private val connection = PetMinMqttState(brokerConnected = true, subscriptionsReady = true, availability = "online")

    @Test fun validTelemetryConfirmsCapabilitiesOnlyUntilItsFreshnessExpires() {
        val state = MqttTelemetry.state(values, connection, 100_000)
        assertTrue(state.canControlPortion(100_001))
        assertFalse(state.expire(165_001).canControl(165_001))
        assertNull(state.expire(165_001).deviceSession)
        assertFalse(state.expire(99_999).servoEnabled)
    }

    @Test fun stringsAndFractionsCannotImpersonateValidTelemetryNumbersOrCapabilities() {
        for ((key, invalid) in listOf("wifiRssi" to "-50", "uptimeSeconds" to 1.5, "sessionId" to "bad", "maxOpenMs" to 3001)) {
            assertThrows(IllegalArgumentException::class.java) { MqttTelemetry.state(values + (key to invalid), connection, 100_000) }
        }
        val disabled = MqttTelemetry.state(values + ("servoEnabled" to "true"), connection, 100_000)
        assertFalse(disabled.canControl(100_000))
    }

    @Test fun unknownAcknowledgementsAreNotPresentedAsExplicitRejectionsOrSuccesses() {
        val ack = mapOf("deviceId" to "esp32-001", "sessionId" to session, "id" to "12345678-1234-1234-1234-123456789012", "action" to "open")
        assertNull(MqttTelemetry.acknowledgement(ack + ("status" to "unknown"), session))
        assertNull(MqttTelemetry.acknowledgement(ack + ("status" to "applied"), "another-session"))
        assertTrue(MqttTelemetry.acknowledgement(ack + ("status" to "applied"), session)!!.applied)
    }

    @Test fun challengeOpeningRequiresExplicitFirmwareCapabilityAndSessionMatchedAcknowledgement() {
        assertFalse(MqttTelemetry.state(values, connection, 100_000).supportsChallengeFeeding)
        assertTrue(MqttTelemetry.state(values + ("supportsChallengeFeeding" to true), connection, 100_000).supportsChallengeFeeding)
        assertFalse(MqttTelemetry.state(values + ("supportsChallengeFeeding" to "true"), connection, 100_000).supportsChallengeFeeding)
        val ack = mapOf("deviceId" to "esp32-001", "sessionId" to session,
            "id" to "12345678-1234-1234-1234-123456789012", "action" to "completeMeal", "status" to "applied")
        assertTrue(MqttTelemetry.acknowledgement(ack, session)!!.applied)
        assertNull(MqttTelemetry.acknowledgement(ack, "other-session"))
    }
}
