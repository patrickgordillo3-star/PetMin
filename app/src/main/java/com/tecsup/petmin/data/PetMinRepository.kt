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

    suspend fun saveFeedingSchedule(schedule: FeedingScheduleEntity) = feedingScheduleDao.upsert(schedule)

    suspend fun deleteFeedingSchedule(schedule: FeedingScheduleEntity) = feedingScheduleDao.delete(schedule)
}
