package com.tecsup.petmin.data.esp32

import org.eclipse.paho.client.mqttv3.MqttException
import org.eclipse.paho.client.mqttv3.MqttSecurityException
import org.junit.Assert.*
import org.junit.Test
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

class MqttDiagnosticsTest {
    @Test fun authenticationAndAuthorizationAreIdentifiedWithoutSecrets() {
        for (code in listOf(4, 5)) {
            val error = MqttException(0, MqttSecurityException(code))
            val message = MqttDiagnostics.connectionError(error)
            assertTrue(message.contains("rechazó el acceso"))
            assertTrue(message.contains("petmin-app-test-001"))
        }
        assertFalse(MqttDiagnostics.connectionError(IllegalStateException("secret-value")).contains("secret-value"))
    }
    @Test fun dnsTlsTimeoutAndUnreachableBrokerHaveSpecificMessages() {
        val cases = listOf(
            UnknownHostException() to "DNS",
            SSLHandshakeException("secret-value") to "TLS",
            SocketTimeoutException() to "tiempo",
            ConnectException() to "8883"
        )
        cases.forEach { (cause, expected) ->
            val message = MqttDiagnostics.connectionError(MqttException(cause))
            assertTrue(message, message.contains(expected))
            assertFalse(message.contains("secret-value"))
        }
    }
    @Test fun rejectedAckSubscriptionIdentifiesTopicAndCannotBeReportedReady() {
        val topics = listOf("availability", "state", "ack")
        assertNull(MqttDiagnostics.subscriptionError(topics, intArrayOf(1, 1, 1)))
        assertTrue(MqttDiagnostics.subscriptionError(topics, intArrayOf(1, 1, 128))!!.contains("ack"))
        assertNotNull(MqttDiagnostics.subscriptionError(topics, intArrayOf(1, 1)))
        assertNotNull(MqttDiagnostics.subscriptionError(topics, null))
    }
}
