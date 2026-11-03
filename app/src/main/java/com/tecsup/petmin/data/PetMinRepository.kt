package com.tecsup.petmin.data

import kotlinx.coroutines.flow.Flow

class PetMinRepository(
    private val petProfileDao: PetProfileDao,
    private val feedingScheduleDao: FeedingScheduleDao
) {
    fun observePetProfile(): Flow<PetProfileEntity?> = petProfileDao.observeProfile()

    suspend fun savePetProfile(profile: PetProfileEntity) = petProfileDao.upsert(profile)

    suspend fun deletePetProfile() = petProfileDao.delete()

    fun observeFeedingSchedules(): Flow<List<FeedingScheduleEntity>> = feedingScheduleDao.observeSchedules()

    suspend fun saveFeedingSchedule(schedule: FeedingScheduleEntity): FeedingScheduleEntity {
        val id = feedingScheduleDao.upsert(schedule.copy(updatedAtEpochMillis = System.currentTimeMillis()))
        return schedule.copy(id = if (schedule.id == 0L) id else schedule.id, updatedAtEpochMillis = System.currentTimeMillis())
    }

    suspend fun deleteFeedingSchedule(schedule: FeedingScheduleEntity) = feedingScheduleDao.delete(schedule)

    suspend fun setFeedingScheduleActive(schedule: FeedingScheduleEntity, active: Boolean) =
        feedingScheduleDao.setActive(schedule.id, active, System.currentTimeMillis())
}
