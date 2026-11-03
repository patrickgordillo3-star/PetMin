package com.tecsup.petmin.data.dispenser

import kotlinx.coroutines.flow.Flow

class DispenserConfigRepository(private val dao: DispenserConfigDao) {
    fun observeConfig(): Flow<DispenserConfigEntity?> = dao.observeConfig()
    suspend fun save(config: DispenserConfigEntity) = dao.save(config)
    suspend fun delete() = dao.delete()
}
