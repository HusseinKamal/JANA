package com.hussein.jana.feature.home.tabs.profile.presentation.settings

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState
import com.hussein.jana.core.designsystem.AppLanguage

data class SettingsUiState(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val isDarkMode: Boolean = false,
    val isNotificationsEnabled: Boolean = true,
    val appVersion: String = "1.0.0 (Build 42)",
) : MviState

sealed interface SettingsIntent : MviIntent {
    data class LanguageSelected(val language: AppLanguage) : SettingsIntent
    data class DarkModeToggled(val enabled: Boolean) : SettingsIntent
    data class NotificationsToggled(val enabled: Boolean) : SettingsIntent
    data object BackClicked : SettingsIntent
}

sealed interface SettingsEffect : MviEffect {
    data object NavigateBack : SettingsEffect
    data class ShowSnackbar(val message: String) : SettingsEffect
}
