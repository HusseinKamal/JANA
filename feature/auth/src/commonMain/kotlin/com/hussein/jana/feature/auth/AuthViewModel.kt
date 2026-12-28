package com.hussein.jana.feature.auth

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import com.hussein.jana.feature.auth.domain.model.AuthError
import com.hussein.jana.feature.auth.domain.model.AuthField
import com.hussein.jana.feature.auth.domain.model.AuthResult
import com.hussein.jana.feature.auth.domain.usecase.GetLastTeacherIdUseCase
import com.hussein.jana.feature.auth.domain.usecase.LoginUseCase
import com.hussein.jana.feature.auth.domain.validation.AuthInputValidator
import kotlinx.coroutines.launch

class AuthViewModel(
    private val login: LoginUseCase,
    private val getLastTeacherId: GetLastTeacherIdUseCase,
) : BaseMviViewModel<LoginState, LoginIntent, LoginEffect>(LoginState()) {

    init {
        viewModelScope.launch {
            val lastTeacherId = getLastTeacherId() ?: return@launch
            if (currentState().teacherId.isBlank()) setState { copy(teacherId = lastTeacherId) }
        }
    }

    override fun onIntent(intent: LoginIntent) = when (intent) {
        is LoginIntent.TeacherIdChanged     -> setState { copy(teacherId = intent.value, teacherIdError = null) }
        is LoginIntent.EmailChanged         -> setState { copy(email = intent.value, emailError = null) }
        is LoginIntent.PasswordChanged      -> setState { copy(password = intent.value, passwordError = null) }
        LoginIntent.TogglePasswordVisibility -> setState { copy(isPasswordVisible = !isPasswordVisible) }
        LoginIntent.ToggleRememberDevice    -> setState { copy(rememberDevice = !rememberDevice) }
        LoginIntent.SignInClicked           -> handleSignIn()
        LoginIntent.ShowSessionExpired      -> setState { copy(generalError = AuthUiError.SESSION_EXPIRED, infoMessage = null) }
        LoginIntent.GoogleSignInClicked     -> sendEffect(LoginEffect.ShowMessage(AuthUiMessage.GOOGLE_COMING_SOON))
        LoginIntent.FacebookSignInClicked   -> sendEffect(LoginEffect.ShowMessage(AuthUiMessage.FACEBOOK_COMING_SOON))
        LoginIntent.ForgotPasswordClicked   -> sendEffect(LoginEffect.NavigateToForgotPassword)
        LoginIntent.RegisterClicked         -> sendEffect(LoginEffect.NavigateToRegister)
        is LoginIntent.ShowInfoMessage      -> setState { copy(infoMessage = intent.message, generalError = null) }
    }

    private fun handleSignIn() {
        val state = currentState()
        if (state.isLoading) return
        val teacherId = state.teacherId.trim()
        val email = state.email.trim()

        val teacherIdError = when {
            teacherId.isEmpty()                         -> AuthUiError.TEACHER_ID_REQUIRED
            !AuthInputValidator.isValidTeacherCode(teacherId) -> AuthUiError.TEACHER_ID_INVALID
            else                                        -> null
        }
        val emailError = when {
            email.isEmpty()                         -> AuthUiError.EMAIL_REQUIRED
            !AuthInputValidator.isValidEmail(email) -> AuthUiError.EMAIL_INVALID
            else                                    -> null
        }
        val passwordError = if (state.password.isBlank()) AuthUiError.PASSWORD_REQUIRED else null

        setState {
            copy(
                teacherIdError = teacherIdError,
                emailError = emailError,
                passwordError = passwordError,
                generalError = null,
                infoMessage = null,
            )
        }
        if (teacherIdError != null || emailError != null || passwordError != null) return

        setState { copy(isLoading = true) }
        viewModelScope.launch {
            val result = login(teacherId, email, state.password)
            setState { copy(isLoading = false) }
            when (result) {
                // TODO: route to verify-email when user.emailVerified == false once an OTP flow exists.
                is AuthResult.Success -> sendEffect(LoginEffect.NavigateToHome)
                is AuthResult.Failure -> showError(result.error)
            }
        }
    }

    private fun showError(error: AuthError) = setState {
        when (error) {
            AuthError.TeacherNotFound -> copy(teacherIdError = AuthUiError.TEACHER_NOT_FOUND)
            AuthError.TeacherNotApproved -> copy(teacherIdError = AuthUiError.TEACHER_NOT_APPROVED)
            is AuthError.Validation -> when (error.field) {
                AuthField.TEACHER_ID -> copy(teacherIdError = AuthUiError.TEACHER_ID_INVALID)
                AuthField.EMAIL      -> copy(emailError = AuthUiError.EMAIL_INVALID)
                AuthField.PASSWORD   -> copy(passwordError = AuthUiError.VALIDATION)
                AuthField.FULL_NAME,
                null                 -> copy(generalError = AuthUiError.VALIDATION)
            }
            else -> copy(generalError = error.toGeneralUiError())
        }
    }
}
