package com.tecsup.petmin.data

import androidx.test.platform.app.InstrumentationRegistry
import com.tecsup.petmin.data.auth.AccountStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File
import java.util.UUID

class FreeQuizOpeningClaimsTest {
    @Test fun concurrentReservationsAndNewInstancesCannotReplayTheSameQuiz() = runBlocking {
        // Use the test application's private files, never the user's account or database.
        val context = InstrumentationRegistry.getInstrumentation().context
        val id = UUID.randomUUID().toString()
        try {
            val results = listOf(
                async(Dispatchers.IO) { AndroidFreeQuizOpeningClaims(context).claim(id) },
                async(Dispatchers.IO) { AndroidFreeQuizOpeningClaims(context).claim(id) }
            ).awaitAll()
            assertEquals(1, results.count { it })
            assertFalse(AndroidFreeQuizOpeningClaims(context).claim(id))
        } finally {
            File(context.noBackupFilesDir, "free-quiz-openings-${AccountStorage.suffix(context)}/$id").delete()
        }
    }
}
