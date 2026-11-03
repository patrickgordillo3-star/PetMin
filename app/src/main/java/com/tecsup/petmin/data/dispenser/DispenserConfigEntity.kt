package com.tecsup.petmin.data.dispenser

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Local, non-secret device details. Wi-Fi credentials must never be stored here. */
@Entity(tableName = "dispenser_config")
data class DispenserConfigEntity(
    @PrimaryKey val id: Int = CONFIG_ID,
    val deviceName: String,
    val hostAddress: String
) {
    companion object {
        const val CONFIG_ID = 1
    }
}
