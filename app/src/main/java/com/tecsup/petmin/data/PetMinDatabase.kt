package com.tecsup.petmin.data

import android.content.Context
import androidx.room.Database
import androidx.room.migration.Migration
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tecsup.petmin.data.dispenser.DispenserConfigDao
import com.tecsup.petmin.data.dispenser.DispenserConfigEntity

@Database(
    entities = [PetProfileEntity::class, FeedingScheduleEntity::class, DispenserConfigEntity::class, FeedingOccurrenceEntity::class],
    version = 10,
    exportSchema = false
)
abstract class PetMinDatabase : RoomDatabase() {
    abstract fun petProfileDao(): PetProfileDao
    abstract fun feedingScheduleDao(): FeedingScheduleDao
    abstract fun dispenserConfigDao(): DispenserConfigDao
    abstract fun feedingOccurrenceDao(): FeedingOccurrenceDao
    abstract fun mealServoDao(): MealServoDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `dispenser_config` (`id` INTEGER NOT NULL, `deviceName` TEXT NOT NULL, `hostAddress` TEXT NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `feeding_schedules` ADD COLUMN `isActive` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `feeding_schedules` ADD COLUMN `petId` INTEGER")
                db.execSQL("ALTER TABLE `feeding_schedules` ADD COLUMN `notificationLeadMinutes` INTEGER NOT NULL DEFAULT 30")
                db.execSQL("ALTER TABLE `feeding_schedules` ADD COLUMN `createdAtEpochMillis` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `feeding_schedules` ADD COLUMN `updatedAtEpochMillis` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `feeding_occurrences` (`occurrenceId` TEXT NOT NULL, `scheduleId` INTEGER NOT NULL, `scheduledAtEpochMillis` INTEGER NOT NULL, `amountGrams` INTEGER NOT NULL, `feedingStatus` TEXT NOT NULL, `missionStatus` TEXT NOT NULL, `questionCount` INTEGER NOT NULL, `correctAnswers` INTEGER NOT NULL, `completedAtEpochMillis` INTEGER, `pointsAwarded` INTEGER NOT NULL, `updatedAtEpochMillis` INTEGER NOT NULL, PRIMARY KEY(`occurrenceId`))")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_feeding_occurrences_scheduleId_scheduledAtEpochMillis` ON `feeding_occurrences` (`scheduleId`, `scheduledAtEpochMillis`)")
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `feeding_schedules` ADD COLUMN `name` TEXT NOT NULL DEFAULT 'Comida'")
                db.execSQL("ALTER TABLE `feeding_schedules` ADD COLUMN `daysOfWeekMask` INTEGER NOT NULL DEFAULT 127")
            }
        }

        /** Normalize defaults across databases upgraded by earlier development builds. */
        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE `feeding_schedules_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timeMinutes` INTEGER NOT NULL, `amountGrams` INTEGER NOT NULL, `isActive` INTEGER NOT NULL DEFAULT 1, `petId` INTEGER, `notificationLeadMinutes` INTEGER NOT NULL DEFAULT 30, `createdAtEpochMillis` INTEGER NOT NULL DEFAULT 0, `updatedAtEpochMillis` INTEGER NOT NULL DEFAULT 0, `name` TEXT NOT NULL DEFAULT 'Comida', `daysOfWeekMask` INTEGER NOT NULL DEFAULT 127)")
                db.execSQL("INSERT INTO `feeding_schedules_new` (`id`, `timeMinutes`, `amountGrams`, `isActive`, `petId`, `notificationLeadMinutes`, `createdAtEpochMillis`, `updatedAtEpochMillis`, `name`, `daysOfWeekMask`) SELECT `id`, `timeMinutes`, `amountGrams`, `isActive`, `petId`, `notificationLeadMinutes`, `createdAtEpochMillis`, `updatedAtEpochMillis`, `name`, `daysOfWeekMask` FROM `feeding_schedules`")
                db.execSQL("DROP TABLE `feeding_schedules`")
                db.execSQL("ALTER TABLE `feeding_schedules_new` RENAME TO `feeding_schedules`")
            }
        }

        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `feeding_schedules` ADD COLUMN `startDateEpochDay` INTEGER")
                db.execSQL("ALTER TABLE `feeding_schedules` ADD COLUMN `endDateEpochDay` INTEGER")
                db.execSQL("ALTER TABLE `feeding_schedules` ADD COLUMN `isOneTime` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Preserve legacy gram records while allowing visual portions without fictitious weights. */
        val MIGRATION_7_8: Migration = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE `feeding_schedules_v8` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timeMinutes` INTEGER NOT NULL, `amountGrams` INTEGER, `isActive` INTEGER NOT NULL DEFAULT 1, `petId` INTEGER, `notificationLeadMinutes` INTEGER NOT NULL DEFAULT 30, `createdAtEpochMillis` INTEGER NOT NULL DEFAULT 0, `updatedAtEpochMillis` INTEGER NOT NULL DEFAULT 0, `name` TEXT NOT NULL DEFAULT 'Comida', `daysOfWeekMask` INTEGER NOT NULL DEFAULT 127, `startDateEpochDay` INTEGER, `endDateEpochDay` INTEGER, `isOneTime` INTEGER NOT NULL DEFAULT 0, `portionLevel` INTEGER)")
                db.execSQL("INSERT INTO `feeding_schedules_v8` (`id`, `timeMinutes`, `amountGrams`, `isActive`, `petId`, `notificationLeadMinutes`, `createdAtEpochMillis`, `updatedAtEpochMillis`, `name`, `daysOfWeekMask`, `startDateEpochDay`, `endDateEpochDay`, `isOneTime`) SELECT `id`, `timeMinutes`, `amountGrams`, `isActive`, `petId`, `notificationLeadMinutes`, `createdAtEpochMillis`, `updatedAtEpochMillis`, `name`, `daysOfWeekMask`, `startDateEpochDay`, `endDateEpochDay`, `isOneTime` FROM `feeding_schedules`")
                db.execSQL("DROP TABLE `feeding_schedules`")
                db.execSQL("ALTER TABLE `feeding_schedules_v8` RENAME TO `feeding_schedules`")
                db.execSQL("CREATE TABLE `feeding_occurrences_v8` (`occurrenceId` TEXT NOT NULL, `scheduleId` INTEGER NOT NULL, `scheduledAtEpochMillis` INTEGER NOT NULL, `amountGrams` INTEGER, `feedingStatus` TEXT NOT NULL, `missionStatus` TEXT NOT NULL, `questionCount` INTEGER NOT NULL, `correctAnswers` INTEGER NOT NULL, `completedAtEpochMillis` INTEGER, `pointsAwarded` INTEGER NOT NULL, `updatedAtEpochMillis` INTEGER NOT NULL, `portionLevel` INTEGER, PRIMARY KEY(`occurrenceId`))")
                db.execSQL("INSERT INTO `feeding_occurrences_v8` (`occurrenceId`, `scheduleId`, `scheduledAtEpochMillis`, `amountGrams`, `feedingStatus`, `missionStatus`, `questionCount`, `correctAnswers`, `completedAtEpochMillis`, `pointsAwarded`, `updatedAtEpochMillis`) SELECT `occurrenceId`, `scheduleId`, `scheduledAtEpochMillis`, `amountGrams`, `feedingStatus`, `missionStatus`, `questionCount`, `correctAnswers`, `completedAtEpochMillis`, `pointsAwarded`, `updatedAtEpochMillis` FROM `feeding_occurrences`")
                db.execSQL("DROP TABLE `feeding_occurrences`")
                db.execSQL("ALTER TABLE `feeding_occurrences_v8` RENAME TO `feeding_occurrences`")
                db.execSQL("CREATE UNIQUE INDEX `index_feeding_occurrences_scheduleId_scheduledAtEpochMillis` ON `feeding_occurrences` (`scheduleId`, `scheduledAtEpochMillis`)")
            }
        }

        val MIGRATION_8_9: Migration = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `feeding_occurrences` ADD COLUMN `questionsSnapshot` TEXT")
            }
        }

        /** Remove the retired measurement columns; preserve IDs, progress and explicitly chosen portions.
         * Routines without a valid visual portion remain paused until an adult adjusts them. */
        val MIGRATION_9_10: Migration = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE `feeding_schedules_v10` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timeMinutes` INTEGER NOT NULL, `isActive` INTEGER NOT NULL DEFAULT 1, `petId` INTEGER, `notificationLeadMinutes` INTEGER NOT NULL DEFAULT 30, `createdAtEpochMillis` INTEGER NOT NULL DEFAULT 0, `updatedAtEpochMillis` INTEGER NOT NULL DEFAULT 0, `name` TEXT NOT NULL DEFAULT 'Comida', `daysOfWeekMask` INTEGER NOT NULL DEFAULT 127, `startDateEpochDay` INTEGER, `endDateEpochDay` INTEGER, `isOneTime` INTEGER NOT NULL DEFAULT 0, `portionLevel` INTEGER)")
                db.execSQL("INSERT INTO `feeding_schedules_v10` (`id`, `timeMinutes`, `isActive`, `petId`, `notificationLeadMinutes`, `createdAtEpochMillis`, `updatedAtEpochMillis`, `name`, `daysOfWeekMask`, `startDateEpochDay`, `endDateEpochDay`, `isOneTime`, `portionLevel`) SELECT `id`, `timeMinutes`, CASE WHEN `portionLevel` BETWEEN 1 AND 100 THEN `isActive` ELSE 0 END, `petId`, `notificationLeadMinutes`, `createdAtEpochMillis`, `updatedAtEpochMillis`, `name`, `daysOfWeekMask`, `startDateEpochDay`, `endDateEpochDay`, `isOneTime`, CASE WHEN `portionLevel` BETWEEN 1 AND 100 THEN `portionLevel` ELSE NULL END FROM `feeding_schedules`")
                db.execSQL("UPDATE sqlite_sequence SET seq = MAX(seq, COALESCE((SELECT seq FROM sqlite_sequence WHERE name = 'feeding_schedules'), 0)) WHERE name = 'feeding_schedules_v10'")
                db.execSQL("DROP TABLE `feeding_schedules`")
                db.execSQL("ALTER TABLE `feeding_schedules_v10` RENAME TO `feeding_schedules`")
                db.execSQL("CREATE TABLE `feeding_occurrences_v10` (`occurrenceId` TEXT NOT NULL, `scheduleId` INTEGER NOT NULL, `scheduledAtEpochMillis` INTEGER NOT NULL, `feedingStatus` TEXT NOT NULL, `missionStatus` TEXT NOT NULL, `questionCount` INTEGER NOT NULL, `correctAnswers` INTEGER NOT NULL, `completedAtEpochMillis` INTEGER, `pointsAwarded` INTEGER NOT NULL, `updatedAtEpochMillis` INTEGER NOT NULL, `portionLevel` INTEGER, `questionsSnapshot` TEXT, PRIMARY KEY(`occurrenceId`))")
                db.execSQL("INSERT INTO `feeding_occurrences_v10` (`occurrenceId`, `scheduleId`, `scheduledAtEpochMillis`, `feedingStatus`, `missionStatus`, `questionCount`, `correctAnswers`, `completedAtEpochMillis`, `pointsAwarded`, `updatedAtEpochMillis`, `portionLevel`, `questionsSnapshot`) SELECT `occurrenceId`, `scheduleId`, `scheduledAtEpochMillis`, `feedingStatus`, `missionStatus`, `questionCount`, `correctAnswers`, `completedAtEpochMillis`, `pointsAwarded`, `updatedAtEpochMillis`, `portionLevel`, `questionsSnapshot` FROM `feeding_occurrences`")
                db.execSQL("DROP TABLE `feeding_occurrences`")
                db.execSQL("ALTER TABLE `feeding_occurrences_v10` RENAME TO `feeding_occurrences`")
                db.execSQL("CREATE UNIQUE INDEX `index_feeding_occurrences_scheduleId_scheduledAtEpochMillis` ON `feeding_occurrences` (`scheduleId`, `scheduledAtEpochMillis`)")
            }
        }

        private val instances = mutableMapOf<String, PetMinDatabase>()

        fun getInstance(context: Context): PetMinDatabase = synchronized(this) {
            val name = com.tecsup.petmin.data.auth.AccountStorage.databaseName(context)
            instances.getOrPut(name) { Room.databaseBuilder(
                context.applicationContext,
                PetMinDatabase::class.java,
                name
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10).build() }
        }
    }
}
