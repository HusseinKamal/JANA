package com.hussein.jana.feature.auth.register

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import com.hussein.jana.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.launch

class RegisterViewModel(
    private val authRepository: AuthRepository,
    private var strings: RegisterStrings = RegisterStrings(),
) : BaseMviViewModel<RegisterState, RegisterIntent, RegisterEffect>(RegisterState()) {

    fun updateStrings(newStrings: RegisterStrings) {
        strings = newStrings
    }

    override fun onIntent(intent: RegisterIntent) = when (intent) {
        is RegisterIntent.PlatformCodeChanged          -> setState { copy(platformCode = intent.value, platformCodeError = null) }
        is RegisterIntent.EmailChanged                 -> setState { copy(email = intent.value, emailError = null) }
        is RegisterIntent.FullNameChanged              -> setState { copy(fullName = intent.value, fullNameError = null) }
        is RegisterIntent.PhoneChanged                 -> setState { copy(phone = intent.value, phoneError = null) }
        is RegisterIntent.PasswordChanged              -> updatePassword(intent.value)
        is RegisterIntent.ConfirmPasswordChanged       -> updateConfirmPassword(intent.value)
        RegisterIntent.TogglePasswordVisibility        -> setState { copy(isPasswordVisible = !isPasswordVisible) }
        RegisterIntent.ToggleConfirmPasswordVisibility -> setState { copy(isConfirmPasswordVisible = !isConfirmPasswordVisible) }
        RegisterIntent.ToggleTerms                     -> setState { copy(acceptedTerms = !acceptedTerms, termsError = null) }
        RegisterIntent.RegisterClicked                 -> handleRegister()
        RegisterIntent.SignInClicked                   -> sendEffect(RegisterEffect.NavigateToSignIn)
    }

    private fun updatePassword(pw: String) {
        val hasMinLength = pw.length >= 10
        val hasUpperCase = pw.any { it.isUpperCase() }
        val hasSymbol    = pw.any { !it.isLetterOrDigit() } || pw.any { it.isDigit() }

        val trueCount = listOf(hasMinLength, hasUpperCase, hasSymbol).count { it }
        val strength = when {
            pw.isEmpty()   -> PasswordStrength.NONE
            trueCount == 1 -> PasswordStrength.WEAK
            trueCount == 2 -> PasswordStrength.MEDIUM
            trueCount >= 3 -> PasswordStrength.STRONG
            else           -> PasswordStrength.NONE
        }

        setState {
            copy(
                password             = pw,
                passwordError        = null,
                passwordStrength     = strength,
                passwordHasMinLength = hasMinLength,
                passwordHasUpperCase = hasUpperCase,
                passwordHasSymbol    = hasSymbol,
            )
        }

        val confirm = currentState().confirmPassword
        if (confirm.isNotEmpty()) {
            updateConfirmPassword(confirm)
        }
    }

    private fun updateConfirmPassword(value: String) {
        setState {
            copy(
                confirmPassword      = value,
                confirmPasswordError = null,
            )
        }
    }

    private fun handleRegister() {
        val s = currentState()

        val platformCodeError = when {
            s.platformCode.isBlank() -> strings.errorPlatformCodeRequired
            s.platformCode.trim().length < 3 -> strings.errorPlatformCodeInvalid
            else -> null
        }

        val emailError = when {
            s.email.isBlank()                             -> strings.errorEmailRequired
            !s.email.contains("@") && s.email.length < 3 -> strings.errorEmailInvalid
            else                                           -> null
        }

        val nameError = when {
            s.fullName.isBlank()         -> strings.errorNameRequired
            s.fullName.trim().length < 2 -> strings.errorNameTooShort
            else                          -> null
        }

        val phoneError = when {
            s.phone.isBlank()    -> strings.errorPhoneRequired
            s.phone.length < 10  -> strings.errorPhoneInvalid
            else                  -> null
        }

        val passwordError = when {
            s.password.length < 10   -> strings.errorPasswordTooShort
            !s.passwordHasUpperCase  -> strings.errorPasswordNoUppercase
            !s.passwordHasSymbol     -> strings.errorPasswordNoSymbol
            else                      -> null
        }

        val confirmError = if (s.confirmPassword != s.password) strings.errorPasswordsMismatch else null

        val termsError = if (!s.acceptedTerms) strings.errorTermsRequired else null

        if (platformCodeError != null || emailError != null || nameError != null ||
            phoneError != null || passwordError != null || confirmError != null || termsError != null
        ) {
            setState {
                copy(
                    platformCodeError    = platformCodeError,
                    emailError           = emailError,
                    fullNameError        = nameError,
                    phoneError           = phoneError,
                    passwordError        = passwordError,
                    confirmPasswordError = confirmError,
                    termsError           = termsError,
                )
            }
            return
        }

        setState { copy(isLoading = true, generalError = null) }
        viewModelScope.launch {
            val result = authRepository.register(
                fullName = s.fullName,
                email = s.email,
                phone = s.phone,
                password = s.password,
                platformCode = s.platformCode,
            )
            setState { copy(isLoading = false) }
            if (result.isSuccess) {
                sendEffect(RegisterEffect.NavigateToHome)
            } else {
                setState { copy(generalError = result.exceptionOrNull()?.message ?: "Registration failed") }
            }
        }
    }
}
