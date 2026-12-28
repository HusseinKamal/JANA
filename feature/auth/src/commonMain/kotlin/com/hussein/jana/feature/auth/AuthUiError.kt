package com.hussein.jana.feature.auth

import androidx.compose.runtime.Composable
import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.auth_error_cannot_reach_server
import com.hussein.jana.core.designsystem.auth_error_email_already_used
import com.hussein.jana.core.designsystem.auth_error_invalid_credentials
import com.hussein.jana.core.designsystem.auth_error_server
import com.hussein.jana.core.designsystem.auth_error_teacher_not_approved
import com.hussein.jana.core.designsystem.auth_error_validation
import com.hussein.jana.core.designsystem.auth_facebook_coming_soon
import com.hussein.jana.core.designsystem.auth_google_coming_soon
import com.hussein.jana.core.designsystem.auth_session_expired
import com.hussein.jana.core.designsystem.error_email_invalid
import com.hussein.jana.core.designsystem.error_email_required
import com.hussein.jana.core.designsystem.error_name_required
import com.hussein.jana.core.designsystem.error_name_too_short
import com.hussein.jana.core.designsystem.error_password_required
import com.hussein.jana.core.designsystem.error_password_too_short
import com.hussein.jana.core.designsystem.error_passwords_mismatch
import com.hussein.jana.core.designsystem.error_teacher_id_invalid
import com.hussein.jana.core.designsystem.error_teacher_id_required
import com.hussein.jana.core.designsystem.error_teacher_not_found
import com.hussein.jana.core.designsystem.error_terms_required
import com.hussein.jana.feature.auth.domain.model.AuthError
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Typed auth errors held in UI state. Screens resolve them to localized text via [message]. */
enum class AuthUiError(internal val resource: StringResource) {
    TEACHER_ID_REQUIRED(Res.string.error_teacher_id_required),
    TEACHER_ID_INVALID(Res.string.error_teacher_id_invalid),
    TEACHER_NOT_FOUND(Res.string.error_teacher_not_found),
    TEACHER_NOT_APPROVED(Res.string.auth_error_teacher_not_approved),
    EMAIL_REQUIRED(Res.string.error_email_required),
    EMAIL_INVALID(Res.string.error_email_invalid),
    PASSWORD_REQUIRED(Res.string.error_password_required),
    PASSWORD_TOO_SHORT(Res.string.error_password_too_short),
    PASSWORDS_MISMATCH(Res.string.error_passwords_mismatch),
    NAME_REQUIRED(Res.string.error_name_required),
    NAME_TOO_SHORT(Res.string.error_name_too_short),
    TERMS_REQUIRED(Res.string.error_terms_required),
    INVALID_CREDENTIALS(Res.string.auth_error_invalid_credentials),
    EMAIL_ALREADY_USED(Res.string.auth_error_email_already_used),
    CANNOT_REACH_SERVER(Res.string.auth_error_cannot_reach_server),
    SERVER_ERROR(Res.string.auth_error_server),
    VALIDATION(Res.string.auth_error_validation),
    SESSION_EXPIRED(Res.string.auth_session_expired),
}

@Composable
fun AuthUiError.message(): String = stringResource(resource)

/** Transient informational messages shown on the login screen. */
enum class AuthUiMessage(internal val resource: StringResource) {
    GOOGLE_COMING_SOON(Res.string.auth_google_coming_soon),
    FACEBOOK_COMING_SOON(Res.string.auth_facebook_coming_soon),
}

@Composable
fun AuthUiMessage.message(): String = stringResource(resource)

/** Screen-level message for an [AuthError] that is not tied to a specific input field. */
internal fun AuthError.toGeneralUiError(): AuthUiError = when (this) {
    AuthError.InvalidCredentials -> AuthUiError.INVALID_CREDENTIALS
    AuthError.EmailAlreadyUsed -> AuthUiError.EMAIL_ALREADY_USED
    AuthError.TeacherNotFound -> AuthUiError.TEACHER_NOT_FOUND
    AuthError.TeacherNotApproved -> AuthUiError.TEACHER_NOT_APPROVED
    AuthError.Network -> AuthUiError.CANNOT_REACH_SERVER
    AuthError.Server -> AuthUiError.SERVER_ERROR
    AuthError.Unknown -> AuthUiError.SERVER_ERROR
    is AuthError.Validation -> AuthUiError.VALIDATION
}
