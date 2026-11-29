package com.hussein.jana.feature.auth.forgotpassword

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ForgotPasswordViewModel : BaseMviViewModel<ForgotPasswordUiState, ForgotPasswordIntent, ForgotPasswordEffect>(
    ForgotPasswordUiState()
) {

    override fun onIntent(intent: ForgotPasswordIntent) = when (intent) {
        is ForgotPasswordIntent.ContactChanged -> setState { copy(contact = intent.value, error = null) }
        ForgotPasswordIntent.SendCodeClicked -> handleSendCode()
        ForgotPasswordIntent.BackClicked -> sendEffect(ForgotPasswordEffect.NavigateBack)
    }

    private fun handleSendCode() {
        val contact = currentState().contact.trim()
        if (contact.isBlank()) {
            setState { copy(error = "Please enter your email or phone number") }
            return
        }

        setState { copy(isLoading = true, error = null) }
        viewModelScope.launch {
            delay(800)
            setState { copy(isLoading = false) }
            sendEffect(ForgotPasswordEffect.NavigateToOtp(contact))
        }
    }
}
