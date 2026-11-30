package com.hussein.jana.feature.home.tabs.profile.presentation.platforms

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import com.hussein.jana.feature.home.TeacherGender
import com.hussein.jana.feature.home.tabs.profile.domain.model.SavedPlatform
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SavedPlatformsViewModel : BaseMviViewModel<SavedPlatformsUiState, SavedPlatformsIntent, SavedPlatformsEffect>(
    SavedPlatformsUiState(
        platforms = listOf(
            SavedPlatform(
                code = "MATH101",
                teacherName = "Ahmed",
                teacherGender = TeacherGender.MALE,
                subject = "Mathematics",
                isActive = true,
            ),
            SavedPlatform(
                code = "PHYS202",
                teacherName = "Mona",
                teacherGender = TeacherGender.FEMALE,
                subject = "Physics",
                isActive = false,
            ),
            SavedPlatform(
                code = "CHEM303",
                teacherName = "Tarek",
                teacherGender = TeacherGender.MALE,
                subject = "Chemistry",
                isActive = false,
            ),
        )
    )
) {

    override fun onIntent(intent: SavedPlatformsIntent) = when (intent) {
        is SavedPlatformsIntent.SwitchPlatformClicked -> handleSwitchPlatform(intent.code)
        is SavedPlatformsIntent.RemovePlatformClicked -> handleRemovePlatform(intent.code)
        SavedPlatformsIntent.ShowAddDialogClicked -> setState { copy(isAddDialogVisible = true, newCode = "", dialogError = null) }
        SavedPlatformsIntent.DismissAddDialogClicked -> setState { copy(isAddDialogVisible = false) }
        is SavedPlatformsIntent.NewCodeChanged -> setState { copy(newCode = intent.value, dialogError = null) }
        SavedPlatformsIntent.SubmitNewPlatformClicked -> handleSubmitNewPlatform()
        SavedPlatformsIntent.BackClicked -> sendEffect(SavedPlatformsEffect.NavigateBack)
    }

    private fun handleSwitchPlatform(code: String) {
        val updated = currentState().platforms.map { platform ->
            platform.copy(isActive = platform.code == code)
        }
        setState { copy(platforms = updated) }
        sendEffect(SavedPlatformsEffect.ShowSnackbar("Switched active teacher platform!"))
    }

    private fun handleRemovePlatform(code: String) {
        val currentList = currentState().platforms
        if (currentList.size <= 1) {
            sendEffect(SavedPlatformsEffect.ShowSnackbar("Cannot remove your only teacher platform."))
            return
        }

        val updated = currentList.filterNot { it.code == code }
        val finalUpdated = if (updated.none { it.isActive }) {
            updated.mapIndexed { index, platform -> platform.copy(isActive = index == 0) }
        } else {
            updated
        }

        setState { copy(platforms = finalUpdated) }
        sendEffect(SavedPlatformsEffect.ShowSnackbar("Platform removed."))
    }

    private fun handleSubmitNewPlatform() {
        val code = currentState().newCode.trim().uppercase()
        if (code.isBlank()) {
            setState { copy(dialogError = "Please enter a valid platform code") }
            return
        }

        if (currentState().platforms.any { it.code == code }) {
            setState { copy(dialogError = "This platform code is already added") }
            return
        }

        setState { copy(isLoading = true, dialogError = null) }
        viewModelScope.launch {
            delay(800)
            val newPlatform = SavedPlatform(
                code = code,
                teacherName = "Prof. ${code.take(4)}",
                teacherGender = TeacherGender.MALE,
                subject = "General Education",
                isActive = false,
            )
            setState {
                copy(
                    isLoading = false,
                    isAddDialogVisible = false,
                    platforms = platforms + newPlatform,
                )
            }
            sendEffect(SavedPlatformsEffect.ShowSnackbar("Teacher platform added successfully!"))
        }
    }
}
