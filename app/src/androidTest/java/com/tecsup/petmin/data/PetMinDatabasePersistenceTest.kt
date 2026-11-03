package com.tecsup.petmin.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test
    fun versionOneDatabaseMigratesWithoutLosingProfileOrSchedules() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "petmin-v1-migration-test.db"
        context.deleteDatabase(databaseName)
        val legacyFile = context.getDatabasePath(databaseName)
        legacyFile.parentFile?.mkdirs()

        val legacy = SQLiteDatabase.openOrCreateDatabase(legacyFile, null)
        legacy.execSQL("CREATE TABLE pet_profile (id INTEGER NOT NULL PRIMARY KEY, name TEXT NOT NULL, species TEXT NOT NULL, ageYears INTEGER)")
        legacy.execSQL("CREATE TABLE feeding_schedules (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, timeMinutes INTEGER NOT NULL, amountGrams INTEGER NOT NULL)")
        legacy.execSQL("INSERT INTO pet_profile (id, name, species, ageYears) VALUES (1, 'Luna', 'perro', 3)")
        legacy.execSQL("INSERT INTO feeding_schedules (id, timeMinutes, amountGrams) VALUES (1, 480, 40)")
        legacy.version = 1
        legacy.close()

        var database = Room.databaseBuilder(context, PetMinDatabase::class.java, databaseName)
            .addMigrations(PetMinDatabase.MIGRATION_1_2, PetMinDatabase.MIGRATION_2_3, PetMinDatabase.MIGRATION_3_4, PetMinDatabase.MIGRATION_4_5, PetMinDatabase.MIGRATION_5_6)
            .build()
        try {
            assertEquals(PetProfileEntity(name = "Luna", species = "perro", ageYears = 3), database.petProfileDao().observeProfile().first())
            assertEquals(480, database.feedingScheduleDao().observeSchedules().first().single().timeMinutes)
            assertTrue(database.feedingScheduleDao().observeSchedules().first().single().isActive)
            assertEquals("Comida", database.feedingScheduleDao().observeSchedules().first().single().name)
            assertEquals(127, database.feedingScheduleDao().observeSchedules().first().single().daysOfWeekMask)
            assertNull(database.dispenserConfigDao().observeConfig().first())

            val config = com.tecsup.petmin.data.dispenser.DispenserConfigEntity(deviceName = "Comedor", hostAddress = "petmin.local")
            database.dispenserConfigDao().save(config)
            assertEquals(config, database.dispenserConfigDao().observeConfig().first())
            database.close()

            database = Room.databaseBuilder(context, PetMinDatabase::class.java, databaseName)
                .addMigrations(PetMinDatabase.MIGRATION_1_2, PetMinDatabase.MIGRATION_2_3, PetMinDatabase.MIGRATION_3_4, PetMinDatabase.MIGRATION_4_5, PetMinDatabase.MIGRATION_5_6)
                .build()
            assertEquals(config, database.dispenserConfigDao().observeConfig().first())
        } finally {
            if (database.isOpen) database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun recurringDaysAndMealNamePersistAfterDatabaseReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "petmin-weekly-schedules.db"
        context.deleteDatabase(databaseName)
        var database = openDatabase(context, databaseName)
        try {
            val mondayLunch = FeedingScheduleEntity(
                timeMinutes = 12 * 60,
                amountGrams = 50,
                name = "Almuerzo",
                daysOfWeekMask = DayOfWeekMask.fromDays(setOf(1, 3, 5))
            )
            val sundayDinner = FeedingScheduleEntity(
                timeMinutes = 19 * 60,
                amountGrams = 40,
                name = "Cena",
                daysOfWeekMask = DayOfWeekMask.fromDays(setOf(7))
            )
            database.feedingScheduleDao().upsert(mondayLunch)
            database.feedingScheduleDao().upsert(sundayDinner)
            database.close()

            database = openDatabase(context, databaseName)
            val restored = database.feedingScheduleDao().observeSchedules().first()
            assertEquals(listOf("Almuerzo", "Cena"), restored.map { it.name })
            assertEquals(setOf(1, 3, 5), DayOfWeekMask.toDays(restored[0].daysOfWeekMask))
            assertEquals(setOf(7), DayOfWeekMask.toDays(restored[1].daysOfWeekMask))
            assertEquals(listOf(12 * 60, 19 * 60), restored.map { it.timeMinutes })
        } finally {
            if (database.isOpen) database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun occurrenceAndMissionProgressPersistAfterDatabaseReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "petmin-mission-persistence-test.db"
        context.deleteDatabase(databaseName)
        var database = openDatabase(context, databaseName)
        val occurrence = FeedingOccurrenceEntity("5_1781793000000", 5L, 1781793000000L, 45, missionStatus = "IN_PROGRESS", correctAnswers = 2)
        try {
            database.feedingOccurrenceDao().insertIfAbsent(occurrence)
            database.close()
            database = openDatabase(context, databaseName)
            val restored = database.feedingOccurrenceDao().get(occurrence.occurrenceId)
            assertEquals("IN_PROGRESS", restored?.missionStatus)
            assertEquals(2, restored?.correctAnswers)
            database.feedingOccurrenceDao().completeMission(occurrence.occurrenceId, 5, 1781793001000L, 10)
            assertEquals(10, database.feedingOccurrenceDao().observeTotalPoints().first())
        } finally {
            if (database.isOpen) database.close()
            context.deleteDatabase(databaseName)
        }
    }

    private fun openDatabase(context: Context, databaseName: String): PetMinDatabase =
        Room.databaseBuilder(context, PetMinDatabase::class.java, databaseName).build()
}
