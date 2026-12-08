package com.hussein.jana.feature.auth.register

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState
import com.hussein.jana.feature.auth.AuthUiError

enum class PasswordStrength { NONE, WEAK, MEDIUM, STRONG }

data class RegisterState(
    val teacherId: String = "",
    val teacherIdError: AuthUiError? = null,
    val email: String = "",
    val emailError: AuthUiError? = null,
    val fullName: String = "",
    val fullNameError: AuthUiError? = null,
    val password: String = "",
    val passwordError: AuthUiError? = null,
    val passwordStrength: PasswordStrength = PasswordStrength.NONE,
    val passwordHasMinLength: Boolean = false,
    val passwordHasUpperCase: Boolean = false,
    val passwordHasSymbol: Boolean = false,
    val confirmPassword: String = "",
    val confirmPasswordError: AuthUiError? = null,
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,
    /** Client-only consent; never sent to the backend. */
    val acceptedTerms: Boolean = false,
    val termsError: AuthUiError? = null,
    val isLoading: Boolean = false,
    val generalError: AuthUiError? = null,
) : MviState

sealed interface RegisterIntent : MviIntent {
    data class TeacherIdChanged(val value: String) : RegisterIntent
    data class EmailChanged(val value: String) : RegisterIntent
    data class FullNameChanged(val value: String) : RegisterIntent
    data class PasswordChanged(val value: String) : RegisterIntent
    data class ConfirmPasswordChanged(val value: String) : RegisterIntent
    data object TogglePasswordVisibility : RegisterIntent
    data object ToggleConfirmPasswordVisibility : RegisterIntent
    data object ToggleTerms : RegisterIntent
    data object RegisterClicked : RegisterIntent
    data object SignInClicked : RegisterIntent
}

sealed interface RegisterEffect : MviEffect {
    data object NavigateToHome : RegisterEffect
    data object NavigateToSignIn : RegisterEffect
}
