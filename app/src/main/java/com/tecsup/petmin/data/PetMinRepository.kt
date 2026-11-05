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

    /** Saves every edited routine and removes explicitly deleted ones in one Room transaction. */
    suspend fun saveFeedingPlan(
        schedules: List<FeedingScheduleEntity>,
        deletedScheduleIds: List<Long>
    ): List<FeedingScheduleEntity> {
        val updatedAt = System.currentTimeMillis()
        val timestamped = schedules.map { it.copy(updatedAtEpochMillis = updatedAt) }
        val ids = feedingScheduleDao.savePlan(timestamped, deletedScheduleIds)
        return timestamped.mapIndexed { index, schedule ->
            schedule.copy(id = if (schedule.id == 0L) ids[index] else schedule.id)
        }
    }

    suspend fun deleteFeedingSchedule(schedule: FeedingScheduleEntity) = feedingScheduleDao.delete(schedule)

    suspend fun setFeedingScheduleActive(schedule: FeedingScheduleEntity, active: Boolean) =
        feedingScheduleDao.setActive(schedule.id, active, System.currentTimeMillis())
}
