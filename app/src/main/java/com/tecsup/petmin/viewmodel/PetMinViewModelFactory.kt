package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.tecsup.petmin.data.PetMinRepository
import com.tecsup.petmin.data.ollama.OllamaChatRepository

class PetMinViewModelFactory(
    private val repository: PetMinRepository,
    private val ollamaChatRepository: OllamaChatRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(PetProfileViewModel::class.java) -> PetProfileViewModel(repository) as T
        modelClass.isAssignableFrom(FeedingViewModel::class.java) -> FeedingViewModel(repository) as T
        modelClass.isAssignableFrom(LearnViewModel::class.java) -> LearnViewModel(ollamaChatRepository) as T
        else -> error("Unknown ViewModel class: ${modelClass.name}")
    }
}
