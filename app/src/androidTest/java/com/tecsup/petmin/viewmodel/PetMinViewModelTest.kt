package com.tecsup.petmin.viewmodel

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tecsup.petmin.data.PetMinDatabase
import com.tecsup.petmin.data.PetMinRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PetMinViewModelTest {
    @Test
    fun profileAndFeedingViewModelsCreateEditAndDeleteRoomRecords() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val database = Room.inMemoryDatabaseBuilder(context, PetMinDatabase::class.java).build()
            try {
                val repository = PetMinRepository(database.petProfileDao(), database.feedingScheduleDao())
                val profileViewModel = PetProfileViewModel(repository)
                val feedingViewModel = FeedingViewModel(repository)

                await { profileViewModel.uiState.first { !it.isLoading } }
                await { feedingViewModel.uiState.first { !it.isLoading } }

                profileViewModel.updateName("Nube")
                profileViewModel.updateSpecies("gato")
                profileViewModel.updateAge("4")
                profileViewModel.saveProfile()
                val savedProfile = await { profileViewModel.uiState.first { it.profile?.name == "Nube" } }
                assertEquals("gato", savedProfile.profile?.species)
                assertEquals(4, savedProfile.profile?.ageYears)

                profileViewModel.updateName("Nube Azul")
                profileViewModel.saveProfile()
                val editedProfile = await { profileViewModel.uiState.first { it.profile?.name == "Nube Azul" } }
                assertEquals(4, editedProfile.profile?.ageYears)
                profileViewModel.deleteProfile()
                await { profileViewModel.uiState.first { it.profile == null && it.noticeMessage == "Perfil eliminado." } }

                feedingViewModel.updateTime("08:30")
                feedingViewModel.updateAmount("45")
                feedingViewModel.saveSchedule()
                val savedSchedules = await { feedingViewModel.uiState.first { it.schedules.size == 1 } }
                val savedSchedule = savedSchedules.schedules.single()
                assertEquals(8 * 60 + 30, savedSchedule.timeMinutes)
                assertEquals(45, savedSchedule.amountGrams)

                feedingViewModel.beginEditing(savedSchedule)
                feedingViewModel.updateAmount("60")
                feedingViewModel.saveSchedule()
                val editedSchedules = await {
                    feedingViewModel.uiState.first { it.schedules.singleOrNull()?.amountGrams == 60 }
                }
                assertEquals(savedSchedule.id, editedSchedules.schedules.single().id)

                feedingViewModel.deleteSchedule(editedSchedules.schedules.single())
                await {
                    feedingViewModel.uiState.first {
                        it.schedules.isEmpty() && it.noticeMessage == "Horario eliminado."
                    }
                }
            } finally {
                database.close()
            }
        }
    }

    private suspend fun <T> await(block: suspend () -> T): T = withTimeout(5_000) { block() }
}
