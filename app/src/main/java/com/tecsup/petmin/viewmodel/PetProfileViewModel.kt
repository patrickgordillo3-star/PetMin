package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.petmin.data.PetProfileEntity
import com.tecsup.petmin.data.PetMinRepository
import com.tecsup.petmin.data.PetProfileValidation
import com.tecsup.petmin.data.PetProfileValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class PetProfileUiState(
    val isLoading: Boolean = true,
    val profile: PetProfileEntity? = null,
    val name: String = "",
    val species: String = "",
    val age: String = "",
    val errorMessage: String? = null,
    val noticeMessage: String? = null,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val loadErrorMessage: String? = null
)

class PetProfileViewModel(private val repository: PetMinRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(PetProfileUiState())
    val uiState: StateFlow<PetProfileUiState> = _uiState.asStateFlow()
    private var profileLoadJob: Job? = null

    init {
        observeProfile()
    }

    fun updateName(value: String) = updateDraft { copy(name = value, errorMessage = null, noticeMessage = null) }
    fun updateSpecies(value: String) = updateDraft { copy(species = value, errorMessage = null, noticeMessage = null) }
    fun updateAge(value: String) = updateDraft { copy(age = value, errorMessage = null, noticeMessage = null) }

    fun saveProfile() {
        val current = _uiState.value
        if (current.isSaving || current.isDeleting || current.isLoading || current.loadErrorMessage != null) return
        when (val validation = PetProfileValidator.validate(current.name, current.species, current.age)) {
            is PetProfileValidation.Invalid -> _uiState.value = current.copy(errorMessage = validation.message, noticeMessage = null)
            is PetProfileValidation.Valid -> {
                _uiState.value = current.copy(isSaving = true, errorMessage = null, noticeMessage = null)
                viewModelScope.launch {
                    try {
                        repository.savePetProfile(
                            PetProfileEntity(
                                name = validation.name,
                                species = validation.species,
                                ageYears = validation.ageYears
                            )
                        )
                        _uiState.value = _uiState.value.copy(
                            isSaving = false,
                            errorMessage = null,
                            noticeMessage = "Perfil guardado en este dispositivo."
                        )
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        _uiState.value = _uiState.value.copy(
                            isSaving = false,
                            errorMessage = "No se pudo guardar el perfil. Inténtalo de nuevo.",
                            noticeMessage = null
                        )
                    }
                }
            }
        }
    }

    fun deleteProfile() {
        val current = _uiState.value
        if (current.isSaving || current.isDeleting || current.profile == null) return
        _uiState.value = current.copy(isDeleting = true, errorMessage = null, noticeMessage = null)
        viewModelScope.launch {
            try {
                repository.deletePetProfile()
                _uiState.value = _uiState.value.copy(
                    isDeleting = false,
                    noticeMessage = "Perfil eliminado.",
                    errorMessage = null
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(
                    isDeleting = false,
                    errorMessage = "No se pudo eliminar el perfil. Inténtalo de nuevo.",
                    noticeMessage = null
                )
            }
        }
    }

    fun retryLoading() {
        if (_uiState.value.isLoading) return
        _uiState.value = _uiState.value.copy(isLoading = true, loadErrorMessage = null)
        observeProfile()
    }

    private fun observeProfile() {
        profileLoadJob?.cancel()
        profileLoadJob = viewModelScope.launch {
            repository.observePetProfile()
                .catch {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        loadErrorMessage = "No se pudo cargar el perfil guardado. Revisa el almacenamiento e inténtalo de nuevo."
                    )
                }
                .collect { profile ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        loadErrorMessage = null,
                        profile = profile,
                        name = profile?.name.orEmpty(),
                        species = profile?.species.orEmpty(),
                        age = profile?.ageYears?.toString().orEmpty()
                    )
                }
        }
    }

    private inline fun updateDraft(transform: PetProfileUiState.() -> PetProfileUiState) {
        _uiState.value = _uiState.value.transform()
    }
}
