package com.hussein.jana.feature.auth

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import com.hussein.jana.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository,
    private var strings: AuthStrings = AuthStrings(),
) : BaseMviViewModel<LoginState, LoginIntent, LoginEffect>(LoginState()) {

    fun updateStrings(newStrings: AuthStrings) {
        strings = newStrings
    }

    override fun onIntent(intent: LoginIntent) = when (intent) {
        is LoginIntent.PlatformCodeChanged  -> setState { copy(platformCode = intent.value) }
        is LoginIntent.IdentifierChanged    -> setState { copy(identifier = intent.value) }
        is LoginIntent.PasswordChanged      -> setState { copy(password = intent.value) }
        LoginIntent.TogglePasswordVisibility -> setState { copy(isPasswordVisible = !isPasswordVisible) }
        LoginIntent.ToggleRememberDevice    -> setState { copy(rememberDevice = !rememberDevice) }
        LoginIntent.SignInClicked           -> handleSignIn()
        LoginIntent.GoogleSignInClicked     -> sendEffect(LoginEffect.ShowSnackbar(strings.googleComingSoon))
        LoginIntent.FacebookSignInClicked   -> sendEffect(LoginEffect.ShowSnackbar(strings.facebookComingSoon))
        LoginIntent.ForgotPasswordClicked   -> sendEffect(LoginEffect.NavigateToForgotPassword)
        LoginIntent.RegisterClicked         -> sendEffect(LoginEffect.NavigateToRegister)
        is LoginIntent.ShowInfoMessage      -> setState { copy(error = intent.message) }
    }

    private fun handleSignIn() {
        val state = currentState()
        if (state.platformCode.isBlank()) {
            setState { copy(error = strings.errorMissingPlatformCode) }
            return
        }
        if (state.identifier.isBlank() || state.password.isBlank()) {
            setState { copy(error = strings.errorMissingFields) }
            return
        }
        setState { copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = authRepository.login(
                email = state.identifier,
                password = state.password,
                platformCode = state.platformCode,
                rememberMe = state.rememberDevice,
            )
            setState { copy(isLoading = false) }
            if (result.isSuccess) {
                sendEffect(LoginEffect.NavigateToHome)
            } else {
                setState { copy(error = result.exceptionOrNull()?.message ?: "Login failed") }
            }
        }
    }
}
