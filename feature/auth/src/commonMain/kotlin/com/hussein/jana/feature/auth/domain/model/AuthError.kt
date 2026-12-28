package com.hussein.jana.feature.auth.domain.model

enum class AuthField { EMAIL, PASSWORD, FULL_NAME, TEACHER_ID }

sealed interface AuthError {
    data object InvalidCredentials : AuthError

    /** Input rejected by the client or the backend. [field] is null when it can't be identified. */
    data class Validation(val field: AuthField?, val message: String?) : AuthError

    data object TeacherNotFound : AuthError

    /** The teacher exists but an admin has not approved their platform yet. */
    data object TeacherNotApproved : AuthError
    data object EmailAlreadyUsed : AuthError
    data object Network : AuthError

    /** The backend failed (HTTP 5xx). Not the student's fault; shown as a server problem. */
    data object Server : AuthError

    data object Unknown : AuthError
}
