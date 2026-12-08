package com.hussein.jana.feature.auth

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState

data class LoginState(
    val teacherId: String          = "",
    val email: String              = "",
    val password: String           = "",
    val isPasswordVisible: Boolean = false,
    /** Client-only preference; never sent to the backend. */
    val rememberDevice: Boolean    = false,
    val isLoading: Boolean         = false,
    val teacherIdError: AuthUiError? = null,
    val emailError: AuthUiError?     = null,
    val passwordError: AuthUiError?  = null,
    val generalError: AuthUiError?   = null,
    val infoMessage: AuthUiMessage?  = null,
) : MviState

sealed interface LoginIntent : MviIntent {
    data class TeacherIdChanged(val value: String) : LoginIntent
    data class EmailChanged(val value: String) : LoginIntent
    data class PasswordChanged(val value: String) : LoginIntent
    data object TogglePasswordVisibility : LoginIntent
    data object ToggleRememberDevice : LoginIntent
    data object SignInClicked : LoginIntent
    /** The server ended the previous session (refresh failed). */
    data object ShowSessionExpired : LoginIntent
    data object GoogleSignInClicked : LoginIntent
    data object FacebookSignInClicked : LoginIntent
    data object ForgotPasswordClicked : LoginIntent
    data object RegisterClicked : LoginIntent
    /** Surfaced from AuthFlow to show a transient info message in the banner slot. */
    data class ShowInfoMessage(val message: AuthUiMessage) : LoginIntent
}

sealed interface LoginEffect : MviEffect {
    data object NavigateToHome : LoginEffect
    data object NavigateToRegister : LoginEffect
    data object NavigateToForgotPassword : LoginEffect
    data class ShowMessage(val message: AuthUiMessage) : LoginEffect
}
