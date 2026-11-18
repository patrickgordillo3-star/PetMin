package com.tecsup.petmin.viewmodel

import com.tecsup.petmin.data.FeedingScheduleDao
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.PetMinRepository
import com.tecsup.petmin.data.PetProfileDao
import com.tecsup.petmin.data.PetProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PetProfileViewModelTest {
    @Before fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun loadsCreatesEditsAndDeletesProfileThroughStateFlow() = runTest {
        val dao = InMemoryPetProfileDao()
        val viewModel = PetProfileViewModel(PetMinRepository(dao, InMemoryFeedingScheduleDao()))

        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.profile)

        viewModel.updateName("  Nube  ")
        viewModel.updateSpecies(" gato ")
        viewModel.updateAge("")
        viewModel.saveProfile()

        assertEquals(PetProfileEntity(name = "Nube", species = "gato", ageYears = null), viewModel.uiState.value.profile)
        assertEquals("Perfil guardado en este dispositivo.", viewModel.uiState.value.noticeMessage)
        assertFalse(viewModel.uiState.value.isSaving)

        viewModel.updateName("Nube Azul")
        viewModel.updateAge("5")
        viewModel.saveProfile()
        assertEquals(PetProfileEntity(name = "Nube Azul", species = "gato", ageYears = 5), viewModel.uiState.value.profile)

        viewModel.deleteProfile()
        assertNull(viewModel.uiState.value.profile)
        assertEquals("Perfil eliminado.", viewModel.uiState.value.noticeMessage)
        assertFalse(viewModel.uiState.value.isDeleting)
    }

    @Test
    fun invalidDraftDoesNotWriteToRepository() = runTest {
        val dao = InMemoryPetProfileDao()
        val viewModel = PetProfileViewModel(PetMinRepository(dao, InMemoryFeedingScheduleDao()))

        viewModel.updateName("Nube")
        viewModel.updateSpecies("gato")
        viewModel.updateAge("101")
        viewModel.saveProfile()

        assertNull(dao.profile.value)
        assertEquals("La edad debe ser un número entre 0 y 100 años.", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun exposesLoadAndPersistenceErrorsAndCanRetryLoad() = runTest {
        val dao = InMemoryPetProfileDao(failObservation = true)
        val viewModel = PetProfileViewModel(PetMinRepository(dao, InMemoryFeedingScheduleDao()))

        assertFalse(viewModel.uiState.value.isLoading)
        assertNotNull(viewModel.uiState.value.loadErrorMessage)

        dao.failObservation = false
        viewModel.retryLoading()
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.loadErrorMessage)

        viewModel.updateName("Nube")
        viewModel.updateSpecies("gato")
        dao.failSave = true
        viewModel.saveProfile()
        assertFalse(viewModel.uiState.value.isSaving)
        assertNotNull(viewModel.uiState.value.errorMessage)
        assertNull(dao.profile.value)

        dao.failSave = false
        viewModel.saveProfile()
        assertNotNull(viewModel.uiState.value.profile)

        dao.failDelete = true
        viewModel.deleteProfile()
        assertFalse(viewModel.uiState.value.isDeleting)
        assertNotNull(viewModel.uiState.value.errorMessage)
        assertNotNull(viewModel.uiState.value.profile)
    }

    private class InMemoryPetProfileDao(
        initial: PetProfileEntity? = null,
        var failObservation: Boolean = false
    ) : PetProfileDao {
        val profile = MutableStateFlow(initial)
        var failSave = false
        var failDelete = false

        override fun observeProfile(profileId: Int): Flow<PetProfileEntity?> =
            if (failObservation) flow { throw IllegalStateException("load failed") } else profile

        override suspend fun upsert(profile: PetProfileEntity) {
            check(!failSave) { "save failed" }
            this.profile.value = profile
        }

        override suspend fun delete(profileId: Int) {
            check(!failDelete) { "delete failed" }
            profile.value = null
        }
    }

    private class InMemoryFeedingScheduleDao : FeedingScheduleDao {
        private val schedules = MutableStateFlow<List<FeedingScheduleEntity>>(emptyList())
        override fun observeSchedules(): Flow<List<FeedingScheduleEntity>> = schedules
        override suspend fun getById(scheduleId: Long): FeedingScheduleEntity? = schedules.value.firstOrNull { it.id == scheduleId }
        override suspend fun getAllSchedules(): List<FeedingScheduleEntity> = schedules.value
        override suspend fun upsert(schedule: FeedingScheduleEntity) = schedule.id.takeIf { it != 0L } ?: 1L
        override suspend fun deleteByIds(scheduleIds: List<Long>) = Unit
        override suspend fun delete(schedule: FeedingScheduleEntity) = Unit
        override suspend fun setActive(scheduleId: Long, active: Boolean, updatedAt: Long) = Unit
    }
}
