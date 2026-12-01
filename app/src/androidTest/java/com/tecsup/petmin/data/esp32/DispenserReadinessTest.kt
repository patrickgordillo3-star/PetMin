package com.tecsup.petmin.data.esp32

import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.tecsup.petmin.data.PetMinDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Opt-in diagnosis. Reads local counts and live telemetry; never publishes a device command. */
class DispenserReadinessTest {
    @Test fun inspectWithoutOpeningOrChangingThePlan(): Unit = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("petmin.readiness") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = PetMinDatabase.getInstance(context)
        val schedules = database.feedingScheduleDao().observeSchedules().first().filter { it.isActive }
        Log.i("PetMinReadiness", "active=${schedules.size}; withoutVisualPortion=${schedules.count { it.portionLevel == null }}")
        val completed = database.feedingOccurrenceDao().observeAll().first().filter { it.missionStatus == "COMPLETED" }
        Log.i("PetMinReadiness", "completed=${completed.size}; completedWithoutPortion=${completed.count { it.portionLevel == null }}; neverSent=${completed.count { it.feedingStatus == "PLANNED" }}")
        val monitor = PetMinMqttMonitor(MqttCredentialStore(context))
        try {
            monitor.restore()
            val device = withTimeoutOrNull(40_000) { monitor.state.first { it.lastReceivedAt != null } }
            if (device == null) {
                val state = monitor.state.value
                Log.i("PetMinReadiness", "No fresh telemetry; savedSession=${state.sessionStarted}; broker=${state.brokerConnected}; subscriptions=${state.subscriptionsReady}; availability=${state.availability}")
                Log.i("PetMinReadiness", MqttDiagnostics.mealUnavailable(state, System.currentTimeMillis()))
            } else {
                Log.i("PetMinReadiness", "online=${device.availability}; enabled=${device.servoEnabled}; timed=${device.supportsTimedOpen}; maxOpenMs=${device.maxOpenMs}; scheduled=${device.supportsScheduledFeeding}; challenge=${device.supportsChallengeFeeding}; planConfirmed=${device.scheduleVersion != null}")
            }
        } finally { monitor.close() } // Preserve the saved credential.
    }
}
