package com.hussein.jana.feature.auth.forgotpassword

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState

data class ForgotPasswordUiState(
    val contact: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
) : MviState

sealed interface ForgotPasswordIntent : MviIntent {
    data class ContactChanged(val value: String) : ForgotPasswordIntent
    data object SendCodeClicked : ForgotPasswordIntent
    data object BackClicked : ForgotPasswordIntent
}

sealed interface ForgotPasswordEffect : MviEffect {
    data class NavigateToOtp(val contact: String) : ForgotPasswordEffect
    data object NavigateBack : ForgotPasswordEffect
}
