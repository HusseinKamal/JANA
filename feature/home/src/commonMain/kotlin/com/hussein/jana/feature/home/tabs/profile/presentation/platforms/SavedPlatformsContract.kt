package com.hussein.jana.feature.home.tabs.profile.presentation.platforms

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState
import com.hussein.jana.feature.home.tabs.profile.domain.model.SavedPlatform

data class SavedPlatformsUiState(
    val platforms: List<SavedPlatform> = emptyList(),
    val isAddDialogVisible: Boolean = false,
    val newCode: String = "",
    val isLoading: Boolean = false,
    val dialogError: String? = null,
) : MviState

sealed interface SavedPlatformsIntent : MviIntent {
    data class SwitchPlatformClicked(val code: String) : SavedPlatformsIntent
    data class RemovePlatformClicked(val code: String) : SavedPlatformsIntent
    data object ShowAddDialogClicked : SavedPlatformsIntent
    data object DismissAddDialogClicked : SavedPlatformsIntent
    data class NewCodeChanged(val value: String) : SavedPlatformsIntent
    data object SubmitNewPlatformClicked : SavedPlatformsIntent
    data object BackClicked : SavedPlatformsIntent
}

sealed interface SavedPlatformsEffect : MviEffect {
    data object NavigateBack : SavedPlatformsEffect
    data class ShowSnackbar(val message: String) : SavedPlatformsEffect
}
