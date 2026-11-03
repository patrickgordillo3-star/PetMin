package com.tecsup.petmin.data.dispenser

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DispenserConfigDao {
    @Query("SELECT * FROM dispenser_config WHERE id = :configId LIMIT 1")
    fun observeConfig(configId: Int = DispenserConfigEntity.CONFIG_ID): Flow<DispenserConfigEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(config: DispenserConfigEntity)

    @Query("DELETE FROM dispenser_config WHERE id = :configId")
    suspend fun delete(configId: Int = DispenserConfigEntity.CONFIG_ID)
}
