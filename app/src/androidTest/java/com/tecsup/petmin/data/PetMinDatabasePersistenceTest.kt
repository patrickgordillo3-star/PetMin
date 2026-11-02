package com.tecsup.petmin.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PetMinDatabasePersistenceTest {
    @Test
    fun profileAndFeedingSchedulePersistAfterDatabaseReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "petmin-persistence-test.db"
        context.deleteDatabase(databaseName)

        var database = openDatabase(context, databaseName)
        try {
            val expectedProfile = PetProfileEntity(name = "Nube", species = "gato", ageYears = 4)
            val expectedSchedule = FeedingScheduleEntity(timeMinutes = 8 * 60 + 30, amountGrams = 45)

            database.petProfileDao().upsert(expectedProfile)
            database.feedingScheduleDao().upsert(expectedSchedule)
            database.close()

            database = openDatabase(context, databaseName)
            val restoredProfile = database.petProfileDao().observeProfile().first()
            val restoredSchedule = database.feedingScheduleDao().observeSchedules().first().single()

            assertEquals(expectedProfile, restoredProfile)
            assertEquals(expectedSchedule.timeMinutes, restoredSchedule.timeMinutes)
            assertEquals(expectedSchedule.amountGrams, restoredSchedule.amountGrams)

            // Exercise update and delete after confirming the data survived reopening.
            val editedProfile = requireNotNull(restoredProfile).copy(ageYears = 5)
            database.petProfileDao().upsert(editedProfile)
            assertEquals(editedProfile, database.petProfileDao().observeProfile().first())
            database.petProfileDao().delete()
            assertNull(database.petProfileDao().observeProfile().first())

            val editedSchedule = restoredSchedule.copy(amountGrams = 60)
            database.feedingScheduleDao().upsert(editedSchedule)
            val scheduleAfterEdit = database.feedingScheduleDao().observeSchedules().first().single()
            assertEquals(editedSchedule, scheduleAfterEdit)
            database.feedingScheduleDao().delete(scheduleAfterEdit)
            assertEquals(emptyList<FeedingScheduleEntity>(), database.feedingScheduleDao().observeSchedules().first())
        } finally {
            if (database.isOpen) database.close()
            context.deleteDatabase(databaseName)
        }
    }

    private fun openDatabase(context: Context, databaseName: String): PetMinDatabase =
        Room.databaseBuilder(context, PetMinDatabase::class.java, databaseName).build()
}
