package com.hussein.jana.feature.auth.register

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import com.hussein.jana.feature.auth.AuthUiError
import com.hussein.jana.feature.auth.domain.model.AuthError
import com.hussein.jana.feature.auth.domain.model.AuthField
import com.hussein.jana.feature.auth.domain.model.AuthResult
import com.hussein.jana.feature.auth.domain.usecase.GetLastTeacherIdUseCase
import com.hussein.jana.feature.auth.domain.usecase.RegisterStudentUseCase
import com.hussein.jana.feature.auth.domain.validation.AuthInputValidator
import com.hussein.jana.feature.auth.toGeneralUiError
import kotlinx.coroutines.launch

class RegisterViewModel(
    private val registerStudent: RegisterStudentUseCase,
    private val getLastTeacherId: GetLastTeacherIdUseCase,
) : BaseMviViewModel<RegisterState, RegisterIntent, RegisterEffect>(RegisterState()) {

    init {
        viewModelScope.launch {
            val lastTeacherId = getLastTeacherId() ?: return@launch
            if (currentState().teacherId.isBlank()) setState { copy(teacherId = lastTeacherId) }
        }
    }

    override fun onIntent(intent: RegisterIntent) = when (intent) {
        is RegisterIntent.TeacherIdChanged             -> setState { copy(teacherId = intent.value, teacherIdError = null) }
        is RegisterIntent.EmailChanged                 -> setState { copy(email = intent.value, emailError = null) }
        is RegisterIntent.FullNameChanged              -> setState { copy(fullName = intent.value, fullNameError = null) }
        is RegisterIntent.PasswordChanged              -> updatePassword(intent.value)
        is RegisterIntent.ConfirmPasswordChanged       -> updateConfirmPassword(intent.value)
        RegisterIntent.TogglePasswordVisibility        -> setState { copy(isPasswordVisible = !isPasswordVisible) }
        RegisterIntent.ToggleConfirmPasswordVisibility -> setState { copy(isConfirmPasswordVisible = !isConfirmPasswordVisible) }
        RegisterIntent.ToggleTerms                     -> setState { copy(acceptedTerms = !acceptedTerms, termsError = null) }
        RegisterIntent.RegisterClicked                 -> handleRegister()
        RegisterIntent.SignInClicked                   -> sendEffect(RegisterEffect.NavigateToSignIn)
    }

    private fun updatePassword(pw: String) {
        // Only the length rule blocks submit (backend minimum); uppercase/symbols raise strength.
        val hasMinLength = pw.length >= AuthInputValidator.MIN_PASSWORD_LENGTH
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
        if (s.isLoading) return
        val teacherId = s.teacherId.trim()
        val email = s.email.trim()
        val fullName = s.fullName.trim()

        val teacherIdError = when {
            teacherId.isEmpty()                        -> AuthUiError.TEACHER_ID_REQUIRED
            !AuthInputValidator.isValidTeacherCode(teacherId) -> AuthUiError.TEACHER_ID_INVALID
            else                                       -> null
        }

        val emailError = when {
            email.isEmpty()                         -> AuthUiError.EMAIL_REQUIRED
            !AuthInputValidator.isValidEmail(email) -> AuthUiError.EMAIL_INVALID
            else                                    -> null
        }

        val nameError = when {
            fullName.isEmpty()  -> AuthUiError.NAME_REQUIRED
            fullName.length < 2 -> AuthUiError.NAME_TOO_SHORT
            else                -> null
        }

        val passwordError =
            if (s.password.length < AuthInputValidator.MIN_PASSWORD_LENGTH) AuthUiError.PASSWORD_TOO_SHORT else null

        val confirmError = if (s.confirmPassword != s.password) AuthUiError.PASSWORDS_MISMATCH else null

        val termsError = if (!s.acceptedTerms) AuthUiError.TERMS_REQUIRED else null

        setState {
            copy(
                teacherIdError       = teacherIdError,
                emailError           = emailError,
                fullNameError        = nameError,
                passwordError        = passwordError,
                confirmPasswordError = confirmError,
                termsError           = termsError,
                generalError         = null,
            )
        }
        if (teacherIdError != null || emailError != null || nameError != null ||
            passwordError != null || confirmError != null || termsError != null
        ) {
            return
        }

        setState { copy(isLoading = true) }
        viewModelScope.launch {
            val result = registerStudent(
                teacherId = teacherId,
                fullName = fullName,
                email = email,
                password = s.password,
            )
            setState { copy(isLoading = false) }
            when (result) {
                // TODO: route to verify-email when user.emailVerified == false once an OTP flow exists.
                is AuthResult.Success -> sendEffect(RegisterEffect.NavigateToHome)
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
                AuthField.PASSWORD   -> copy(passwordError = AuthUiError.PASSWORD_TOO_SHORT)
                AuthField.FULL_NAME  -> copy(fullNameError = AuthUiError.VALIDATION)
                null                 -> copy(generalError = AuthUiError.VALIDATION)
            }
            else -> copy(generalError = error.toGeneralUiError())
        }
    }
}
