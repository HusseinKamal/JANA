package com.hussein.jana.feature.auth.otp

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState

data class OtpVerificationUiState(
    val contact: String = "",
    val otpCode: String = "",
    val resendCountdown: Int = 30,
    val isLoading: Boolean = false,
    val error: String? = null,
) : MviState

sealed interface OtpVerificationIntent : MviIntent {
    data class OtpChanged(val value: String) : OtpVerificationIntent
    data object VerifyClicked : OtpVerificationIntent
    data object ResendClicked : OtpVerificationIntent
    data object BackClicked : OtpVerificationIntent
}

sealed interface OtpVerificationEffect : MviEffect {
    data class NavigateToResetPassword(val contact: String) : OtpVerificationEffect
    data object NavigateBack : OtpVerificationEffect
    data class ShowSnackbar(val message: String) : OtpVerificationEffect
}
