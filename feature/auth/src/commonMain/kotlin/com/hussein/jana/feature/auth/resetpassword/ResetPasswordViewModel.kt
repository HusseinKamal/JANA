package com.hussein.jana.feature.auth.resetpassword

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ResetPasswordViewModel(
    private val contact: String,
) : BaseMviViewModel<ResetPasswordUiState, ResetPasswordIntent, ResetPasswordEffect>(
    ResetPasswordUiState(contact = contact)
) {

    override fun onIntent(intent: ResetPasswordIntent) = when (intent) {
        is ResetPasswordIntent.NewPasswordChanged -> setState { copy(newPassword = intent.value, error = null) }
        is ResetPasswordIntent.ConfirmPasswordChanged -> setState { copy(confirmPassword = intent.value, error = null) }
        ResetPasswordIntent.TogglePasswordVisibility -> setState { copy(isPasswordVisible = !isPasswordVisible) }
        ResetPasswordIntent.SubmitClicked -> handleSubmit()
        ResetPasswordIntent.BackClicked -> sendEffect(ResetPasswordEffect.NavigateBack)
    }

    private fun handleSubmit() {
        val state = currentState()
        if (state.newPassword.isBlank() || state.confirmPassword.isBlank()) {
            setState { copy(error = "Please fill in both password fields") }
            return
        }
        if (state.newPassword != state.confirmPassword) {
            setState { copy(error = "Passwords do not match") }
            return
        }

        setState { copy(isLoading = true, error = null) }
        viewModelScope.launch {
            delay(1000)
            setState { copy(isLoading = false) }
            sendEffect(ResetPasswordEffect.NavigateToLogin)
        }
    }
}
