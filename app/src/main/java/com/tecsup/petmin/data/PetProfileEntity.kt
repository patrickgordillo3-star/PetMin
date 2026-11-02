package com.tecsup.petmin.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pet_profile")
data class PetProfileEntity(
    @PrimaryKey val id: Int = PROFILE_ID,
    val name: String,
    val species: String,
    val ageYears: Int?
) {
    companion object {
        const val PROFILE_ID = 1
    }
}
