package com.hussein.jana.feature.auth.resetpassword

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState

data class ResetPasswordUiState(
    val contact: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
) : MviState

sealed interface ResetPasswordIntent : MviIntent {
    data class NewPasswordChanged(val value: String) : ResetPasswordIntent
    data class ConfirmPasswordChanged(val value: String) : ResetPasswordIntent
    data object TogglePasswordVisibility : ResetPasswordIntent
    data object SubmitClicked : ResetPasswordIntent
    data object BackClicked : ResetPasswordIntent
}

sealed interface ResetPasswordEffect : MviEffect {
    data object NavigateToLogin : ResetPasswordEffect
    data object NavigateBack : ResetPasswordEffect
    data class ShowSnackbar(val message: String) : ResetPasswordEffect
}
