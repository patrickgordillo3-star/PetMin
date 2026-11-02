package com.tecsup.petmin.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PetProfileDao {
    @Query("SELECT * FROM pet_profile WHERE id = :profileId LIMIT 1")
    fun observeProfile(profileId: Int = PetProfileEntity.PROFILE_ID): Flow<PetProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: PetProfileEntity)

    @Query("DELETE FROM pet_profile WHERE id = :profileId")
    suspend fun delete(profileId: Int = PetProfileEntity.PROFILE_ID)
}
