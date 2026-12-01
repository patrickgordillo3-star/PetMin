package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.tecsup.petmin.data.PetMinRepository
import com.tecsup.petmin.data.FeedingMissionRepository
import com.tecsup.petmin.data.FeedingReminderScheduler
import com.tecsup.petmin.data.MealServoRepository
import com.tecsup.petmin.data.dispenser.DispenserConfigRepository
import com.tecsup.petmin.data.esp32.Esp32ConnectionRepository
import com.tecsup.petmin.data.ollama.OllamaChatRepository

class PetMinViewModelFactory(
    private val repository: PetMinRepository,
    private val feedingMissionRepository: FeedingMissionRepository,
    private val feedingReminderScheduler: FeedingReminderScheduler,
    private val ollamaChatRepository: OllamaChatRepository,
    private val dispenserConfigRepository: DispenserConfigRepository,
    private val esp32ConnectionRepository: Esp32ConnectionRepository,
    private val mealServoRepository: MealServoRepository? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(PetProfileViewModel::class.java) -> PetProfileViewModel(repository) as T
        modelClass.isAssignableFrom(FeedingViewModel::class.java) -> FeedingViewModel(repository, feedingReminderScheduler, feedingMissionRepository) as T
        modelClass.isAssignableFrom(LearnViewModel::class.java) -> LearnViewModel(ollamaChatRepository, feedingMissionRepository, mealServoRepository, initialQuestions = emptyList()) as T
        modelClass.isAssignableFrom(DispenserViewModel::class.java) -> DispenserViewModel(dispenserConfigRepository, esp32ConnectionRepository) as T
        else -> error("Unknown ViewModel class: ${modelClass.name}")
    }
}
