package com.tecsup.petmin.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.async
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
    fun visualPortionsPersistForSchedulesAndOccurrences() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "petmin-visual-portions-test.db"
        context.deleteDatabase(name)
        var db = openDatabase(context, name)
        try {
            db.feedingScheduleDao().upsert(FeedingScheduleEntity(timeMinutes = 600, portionLevel = 40))
            val id = db.feedingScheduleDao().upsert(FeedingScheduleEntity(timeMinutes = 720, portionLevel = 73))
            val occurrence = FeedingOccurrenceEntity("visual", id, 1_000, portionLevel = 73)
            db.feedingOccurrenceDao().insertIfAbsent(occurrence)
            db.close()
            db = openDatabase(context, name)
            val rows = db.feedingScheduleDao().getAllSchedules()
            assertEquals(40, rows.first { it.id != id }.portionLevel)
            assertEquals(73, rows.first { it.id == id }.portionLevel)
            assertEquals(occurrence, db.feedingOccurrenceDao().get("visual"))
        } finally {
            if (db.isOpen) db.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun servoAttemptIsClaimedOnceAndSurvivesReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "petmin-servo-claim-test.db"
        context.deleteDatabase(name)
        var db = openDatabase(context, name)
        try {
            val row = FeedingOccurrenceEntity("test-occurrence", 1, 1_000L, portionLevel = 40)
            db.feedingOccurrenceDao().insertIfAbsent(row)
            assertEquals(0, db.mealServoDao().claim(row.occurrenceId, 2_000))
            db.feedingOccurrenceDao().upsert(row.copy(missionStatus = "COMPLETED", correctAnswers = 5))
            val attempts = (1..8).map {
                async(kotlinx.coroutines.Dispatchers.IO) {
                    db.mealServoDao().claim(row.occurrenceId, 2_000)
                }
            }
            assertEquals(1, attempts.sumOf { it.await() })
            db.mealServoDao().finish(row.occurrenceId, "SERVO_APPLIED", 3_000)
            db.close()
            db = openDatabase(context, name)
            assertEquals("SERVO_APPLIED", db.feedingOccurrenceDao().get(row.occurrenceId)!!.feedingStatus)
            assertEquals(0, db.mealServoDao().claim(row.occurrenceId, 4_000))
        } finally {
            if (db.isOpen) db.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun profileAndFeedingSchedulePersistAfterDatabaseReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "petmin-persistence-test.db"
        context.deleteDatabase(databaseName)

        var database = openDatabase(context, databaseName)
        try {
            val expectedProfile = PetProfileEntity(name = "Nube", species = "gato", ageYears = 4)
            val expectedSchedule = FeedingScheduleEntity(timeMinutes = 8 * 60 + 30, portionLevel = 45)

            database.petProfileDao().upsert(expectedProfile)
            database.feedingScheduleDao().upsert(expectedSchedule)
            database.close()

            database = openDatabase(context, databaseName)
            val restoredProfile = database.petProfileDao().observeProfile().first()
            val restoredSchedule = database.feedingScheduleDao().observeSchedules().first().single()

            assertEquals(expectedProfile, restoredProfile)
            assertEquals(expectedSchedule.timeMinutes, restoredSchedule.timeMinutes)
            assertEquals(expectedSchedule.portionLevel, restoredSchedule.portionLevel)

            // Exercise update and delete after confirming the data survived reopening.
            val editedProfile = requireNotNull(restoredProfile).copy(ageYears = 5)
            database.petProfileDao().upsert(editedProfile)
            assertEquals(editedProfile, database.petProfileDao().observeProfile().first())
            database.petProfileDao().delete()
            assertNull(database.petProfileDao().observeProfile().first())

            val editedSchedule = restoredSchedule.copy(portionLevel = 60)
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
            .addMigrations(PetMinDatabase.MIGRATION_1_2, PetMinDatabase.MIGRATION_2_3, PetMinDatabase.MIGRATION_3_4, PetMinDatabase.MIGRATION_4_5, PetMinDatabase.MIGRATION_5_6, PetMinDatabase.MIGRATION_6_7, PetMinDatabase.MIGRATION_7_8, PetMinDatabase.MIGRATION_8_9, PetMinDatabase.MIGRATION_9_10)
            .build()
        try {
            assertEquals(PetProfileEntity(name = "Luna", species = "perro", ageYears = 3), database.petProfileDao().observeProfile().first())
            assertEquals(480, database.feedingScheduleDao().observeSchedules().first().single().timeMinutes)
            assertEquals(false, database.feedingScheduleDao().observeSchedules().first().single().isActive)
            assertNull(database.feedingScheduleDao().observeSchedules().first().single().portionLevel)
            assertEquals("Comida", database.feedingScheduleDao().observeSchedules().first().single().name)
            assertEquals(127, database.feedingScheduleDao().observeSchedules().first().single().daysOfWeekMask)
            assertNull(database.dispenserConfigDao().observeConfig().first())

            val config = com.tecsup.petmin.data.dispenser.DispenserConfigEntity(deviceName = "Comedor", hostAddress = "petmin.local")
            database.dispenserConfigDao().save(config)
            assertEquals(config, database.dispenserConfigDao().observeConfig().first())
            database.close()

            database = Room.databaseBuilder(context, PetMinDatabase::class.java, databaseName)
                .addMigrations(PetMinDatabase.MIGRATION_1_2, PetMinDatabase.MIGRATION_2_3, PetMinDatabase.MIGRATION_3_4, PetMinDatabase.MIGRATION_4_5, PetMinDatabase.MIGRATION_5_6, PetMinDatabase.MIGRATION_6_7, PetMinDatabase.MIGRATION_7_8, PetMinDatabase.MIGRATION_8_9, PetMinDatabase.MIGRATION_9_10)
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
                portionLevel = 50,
                name = "Almuerzo",
                daysOfWeekMask = DayOfWeekMask.fromDays(setOf(1, 3, 5)),
                startDateEpochDay = FeedingCalendarPlanner.dateEpochDay(2026, java.util.Calendar.JUNE, 1),
                endDateEpochDay = FeedingCalendarPlanner.dateEpochDay(2026, java.util.Calendar.JUNE, 30)
            )
            val sundayDinner = FeedingScheduleEntity(
                timeMinutes = 19 * 60,
                portionLevel = 40,
                name = "Cena",
                daysOfWeekMask = DayOfWeekMask.fromDays(setOf(7))
            )
            val singleSnack = FeedingScheduleEntity(
                timeMinutes = 15 * 60,
                portionLevel = 20,
                name = "Merienda especial",
                daysOfWeekMask = DayOfWeekMask.fromDays(setOf(1)),
                startDateEpochDay = FeedingCalendarPlanner.dateEpochDay(2026, java.util.Calendar.JUNE, 17),
                isOneTime = true
            )
            database.feedingScheduleDao().upsert(mondayLunch)
            database.feedingScheduleDao().upsert(sundayDinner)
            database.feedingScheduleDao().upsert(singleSnack)
            database.close()

            database = openDatabase(context, databaseName)
            val restored = database.feedingScheduleDao().observeSchedules().first()
            val byName = restored.associateBy { it.name }
            assertEquals(setOf(1, 3, 5), DayOfWeekMask.toDays(requireNotNull(byName["Almuerzo"]).daysOfWeekMask))
            assertEquals(setOf(7), DayOfWeekMask.toDays(requireNotNull(byName["Cena"]).daysOfWeekMask))
            assertEquals(FeedingCalendarPlanner.dateEpochDay(2026, java.util.Calendar.JUNE, 1), byName["Almuerzo"]?.startDateEpochDay)
            assertEquals(FeedingCalendarPlanner.dateEpochDay(2026, java.util.Calendar.JUNE, 30), byName["Almuerzo"]?.endDateEpochDay)
            assertEquals(true, byName["Merienda especial"]?.isOneTime)
            assertEquals(FeedingCalendarPlanner.dateEpochDay(2026, java.util.Calendar.JUNE, 17), byName["Merienda especial"]?.startDateEpochDay)
        } finally {
            if (database.isOpen) database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun multipleMealsOnOneDatePersistAndCanBeEditedOrDeletedIndividually() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "petmin-multiple-meals.db"
        context.deleteDatabase(databaseName)
        val day = FeedingCalendarPlanner.dateEpochDay(2026, java.util.Calendar.JUNE, 22)
        var database = openDatabase(context, databaseName)
        try {
            val breakfast = FeedingScheduleEntity(
                timeMinutes = 8 * 60,
                portionLevel = 40,
                name = "Desayuno",
                daysOfWeekMask = DayOfWeekMask.ALL_DAYS,
                startDateEpochDay = day
            )
            val lunch = FeedingScheduleEntity(
                timeMinutes = 13 * 60,
                portionLevel = 50,
                name = "Almuerzo",
                daysOfWeekMask = DayOfWeekMask.ALL_DAYS,
                startDateEpochDay = day
            )
            val singleMeal = FeedingScheduleEntity(
                timeMinutes = 19 * 60,
                portionLevel = 35,
                name = "Comida única",
                daysOfWeekMask = DayOfWeekMask.fromDays(setOf(1)),
                startDateEpochDay = day,
                isOneTime = true
            )
            val insertedIds = database.feedingScheduleDao().savePlan(listOf(breakfast, lunch, singleMeal), emptyList())
            assertEquals(3, insertedIds.distinct().size)
            database.close()

            database = openDatabase(context, databaseName)
            var schedules = database.feedingScheduleDao().observeSchedules().first()
            assertEquals(3, schedules.size)
            assertEquals(listOf("Desayuno", "Almuerzo", "Comida única"), FeedingCalendarPlanner.mealsForDate(schedules, day).map { it.schedule.name })

            val breakfastAfterEdit = schedules.first { it.name == "Desayuno" }.copy(portionLevel = 42)
            database.feedingScheduleDao().savePlan(
                listOf(breakfastAfterEdit, schedules.first { it.name == "Comida única" }),
                listOf(schedules.first { it.name == "Almuerzo" }.id)
            )
            schedules = database.feedingScheduleDao().observeSchedules().first()
            assertEquals(2, schedules.size)
            assertEquals(42, schedules.first { it.name == "Desayuno" }.portionLevel)
            assertTrue(schedules.any { it.name == "Comida única" && it.isOneTime })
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
        val occurrence = FeedingOccurrenceEntity("5_1781793000000", 5L, 1781793000000L, portionLevel = 45, missionStatus = "IN_PROGRESS", correctAnswers = 2)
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
