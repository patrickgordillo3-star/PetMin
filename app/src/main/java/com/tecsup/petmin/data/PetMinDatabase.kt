package com.tecsup.petmin.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PetProfileEntity::class, FeedingScheduleEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PetMinDatabase : RoomDatabase() {
    abstract fun petProfileDao(): PetProfileDao
    abstract fun feedingScheduleDao(): FeedingScheduleDao

    companion object {
        @Volatile
        private var instance: PetMinDatabase? = null

        fun getInstance(context: Context): PetMinDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                PetMinDatabase::class.java,
                "petmin.db"
            ).build().also { instance = it }
        }
    }
}
