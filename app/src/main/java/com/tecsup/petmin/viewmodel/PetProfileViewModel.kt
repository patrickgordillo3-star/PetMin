package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.petmin.data.PetMinRepository
import com.tecsup.petmin.data.PetProfileEntity
import com.tecsup.petmin.data.PetProfileValidation
import com.tecsup.petmin.data.PetProfileValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

data class PetProfileUiState(
    val isLoading: Boolean = true,
    val profile: PetProfileEntity? = null,
    val name: String = "",
    val species: String = "",
    val age: String = "",
    val errorMessage: String? = null,
    val noticeMessage: String? = null
)

class PetProfileViewModel(private val repository: PetMinRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(PetProfileUiState())
    val uiState: StateFlow<PetProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observePetProfile().collect { profile ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    profile = profile,
                    name = profile?.name.orEmpty(),
                    species = profile?.species.orEmpty(),
                    age = profile?.ageYears?.toString().orEmpty()
                )
            }
        }
    }

    fun updateName(value: String) = updateDraft { copy(name = value, errorMessage = null, noticeMessage = null) }
    fun updateSpecies(value: String) = updateDraft { copy(species = value, errorMessage = null, noticeMessage = null) }
    fun updateAge(value: String) = updateDraft { copy(age = value, errorMessage = null, noticeMessage = null) }

    fun saveProfile() {
        val current = _uiState.value
        when (val validation = PetProfileValidator.validate(current.name, current.species, current.age)) {
            is PetProfileValidation.Invalid -> _uiState.value = current.copy(errorMessage = validation.message, noticeMessage = null)
            is PetProfileValidation.Valid -> viewModelScope.launch {
                runCatching {
                    repository.savePetProfile(
                        PetProfileEntity(
                            name = validation.name,
                            species = validation.species,
                            ageYears = validation.ageYears
                        )
                    )
                }.onSuccess {
                    _uiState.value = _uiState.value.copy(errorMessage = null, noticeMessage = "Perfil guardado en este dispositivo.")
                }.onFailure {
                    _uiState.value = _uiState.value.copy(errorMessage = "No se pudo guardar el perfil. Inténtalo de nuevo.", noticeMessage = null)
                }
            }
        }
    }

    fun deleteProfile() {
        viewModelScope.launch {
            runCatching { repository.deletePetProfile() }
                .onSuccess { _uiState.value = _uiState.value.copy(noticeMessage = "Perfil eliminado.", errorMessage = null) }
                .onFailure { _uiState.value = _uiState.value.copy(errorMessage = "No se pudo eliminar el perfil.", noticeMessage = null) }
        }
    }

    private inline fun updateDraft(transform: PetProfileUiState.() -> PetProfileUiState) {
        _uiState.value = _uiState.value.transform()
    }
}
