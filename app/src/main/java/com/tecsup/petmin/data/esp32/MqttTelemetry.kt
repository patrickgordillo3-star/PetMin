package com.tecsup.petmin.data.esp32

/** Strict protocol decoding, shared by the transport and JVM regression tests. */
object MqttTelemetry {
    val fields = listOf("deviceId", "sessionId", "wifiRssi", "uptimeSeconds", "servoEnabled", "supportsTimedOpen", "maxOpenMs",
        "supportsScheduledFeeding", "supportsChallengeFeeding", "scheduleVersion", "lastAutoAt", "lastAutoStatus", "id", "action", "status", "reason")
    private val sessionPattern = Regex("[a-f0-9]{32}")
    private val versionPattern = Regex("[a-f0-9]{64}")
    private val uuidPattern = Regex("[a-fA-F0-9]{8}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{12}")

    private fun integer(value: Any?): Long? = when (value) { is Int -> value.toLong(); is Long -> value; else -> null }

    fun state(values: Map<String, Any?>, previous: PetMinMqttState, now: Long): PetMinMqttState {
        require(values["deviceId"] == "esp32-001")
        val session = values["sessionId"] as? String
        require(session != null && sessionPattern.matches(session))
        val rssi = integer(values["wifiRssi"])
        val uptime = integer(values["uptimeSeconds"])
        require(rssi != null && rssi in -127..0 && uptime != null && uptime >= 0)
        val enabled = values["servoEnabled"] as? Boolean ?: false
        val timed = values["supportsTimedOpen"] as? Boolean ?: false
        val maximum = integer(values["maxOpenMs"])?.takeIf { it in 1..3000 }?.toInt()
        require(!timed || maximum != null)
        val automatic = values["supportsScheduledFeeding"] as? Boolean ?: false
        val version = values["scheduleVersion"] as? String
        require(!automatic || (timed && version != null && (version.isEmpty() || versionPattern.matches(version))))
        val lastAt = integer(values["lastAutoAt"])?.takeIf { it in 1..253_402_300_799L }
        val lastStatus = (values["lastAutoStatus"] as? String)?.takeIf { it in setOf("applied", "skipped", "unknown") }
        return previous.copy(wifiRssi = rssi.toInt(), uptimeSeconds = uptime, lastReceivedAt = now,
            servoEnabled = enabled, deviceSession = session, supportsTimedOpen = timed, maxOpenMs = maximum,
            supportsScheduledFeeding = automatic, supportsChallengeFeeding = automatic && values["supportsChallengeFeeding"] == true,
            scheduleVersion = version?.takeIf(versionPattern::matches),
            lastAutoAt = lastAt, lastAutoStatus = if (lastAt != null) lastStatus else null, error = null)
    }

    fun acknowledgement(values: Map<String, Any?>, currentSession: String?): ServoAcknowledgement? {
        if (values["deviceId"] != "esp32-001" || currentSession == null || values["sessionId"] != currentSession) return null
        val id = values["id"] as? String ?: return null
        val action = values["action"] as? String ?: return null
        val status = values["status"] as? String ?: return null
        if (!uuidPattern.matches(id) || action !in setOf("open", "close", "configureSchedule", "completeMeal") || status !in setOf("applied", "rejected")) return null
        val reason = (values["reason"] as? String)?.takeIf { it in setOf("storage_error", "clock_invalid", "plan_mismatch",
            "outside_window", "previous_attempt", "servo_disabled", "servo_busy", "meal_not_found") }
        return ServoAcknowledgement(id, action, status == "applied", if (status == "rejected") reason else null)
    }
}
