package com.hussein.jana.feature.auth.otp

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class OtpVerificationViewModel(
    private val contact: String,
) : BaseMviViewModel<OtpVerificationUiState, OtpVerificationIntent, OtpVerificationEffect>(
    OtpVerificationUiState(contact = contact)
) {

    init {
        startResendTimer()
    }

    override fun onIntent(intent: OtpVerificationIntent) = when (intent) {
        is OtpVerificationIntent.OtpChanged -> setState { copy(otpCode = intent.value, error = null) }
        OtpVerificationIntent.VerifyClicked -> handleVerify()
        OtpVerificationIntent.ResendClicked -> handleResend()
        OtpVerificationIntent.BackClicked -> sendEffect(OtpVerificationEffect.NavigateBack)
    }

    private fun handleVerify() {
        val code = currentState().otpCode
        if (code.length < 4) {
            setState { copy(error = "Please enter the complete 4-digit code") }
            return
        }

        setState { copy(isLoading = true, error = null) }
        viewModelScope.launch {
            delay(800)
            setState { copy(isLoading = false) }
            sendEffect(OtpVerificationEffect.NavigateToResetPassword(contact))
        }
    }

    private fun handleResend() {
        if (currentState().resendCountdown > 0) return
        setState { copy(resendCountdown = 30) }
        sendEffect(OtpVerificationEffect.ShowSnackbar("Verification code resent"))
        startResendTimer()
    }

    private fun startResendTimer() {
        viewModelScope.launch {
            while (currentState().resendCountdown > 0) {
                delay(1000)
                setState { copy(resendCountdown = resendCountdown - 1) }
            }
        }
    }
}
