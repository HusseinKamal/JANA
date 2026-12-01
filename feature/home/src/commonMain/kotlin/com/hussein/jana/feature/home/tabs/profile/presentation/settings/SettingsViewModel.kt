package com.hussein.jana.feature.home.tabs.profile.presentation.settings

import com.hussein.jana.core.common.mvi.BaseMviViewModel

class SettingsViewModel : BaseMviViewModel<SettingsUiState, SettingsIntent, SettingsEffect>(
    SettingsUiState()
) {

    override fun onIntent(intent: SettingsIntent) = when (intent) {
        is SettingsIntent.LanguageSelected -> setState { copy(language = intent.language) }
        is SettingsIntent.DarkModeToggled -> setState { copy(isDarkMode = intent.enabled) }
        is SettingsIntent.NotificationsToggled -> setState { copy(isNotificationsEnabled = intent.enabled) }
        SettingsIntent.BackClicked -> sendEffect(SettingsEffect.NavigateBack)
    }
}
