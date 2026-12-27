package com.hussein.jana.feature.auth.data.mapper

import com.hussein.jana.feature.auth.data.remote.dto.ApiErrorDto
import com.hussein.jana.feature.auth.domain.model.AuthError
import com.hussein.jana.feature.auth.domain.model.AuthField
import io.ktor.client.call.body
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException

/** The backend call that failed; the same status code means different things per call. */
enum class AuthCall { LOGIN, REGISTER, BRANDING, REFRESH, LOGOUT }

private const val CODE_VALIDATION = "VALIDATION_ERROR"

/** Maps a failed backend call to a typed [AuthError]. Rethrows [CancellationException]. */
suspend fun Throwable.toAuthError(call: AuthCall): AuthError = when (this) {
    is CancellationException -> throw this
    is ResponseException -> toAuthError(call)
    is HttpRequestTimeoutException,
    is ConnectTimeoutException,
    is SocketTimeoutException,
    is IOException -> AuthError.Network
    else -> AuthError.Unknown
}

private suspend fun ResponseException.toAuthError(call: AuthCall): AuthError {
    val status = response.status.value
    val body = runCatching { response.body<ApiErrorDto>() }.getOrNull()
    val code = body?.code.orEmpty().uppercase()
    return when {
        call == AuthCall.BRANDING && (status == 404 || status == 400) -> AuthError.TeacherNotFound
        call == AuthCall.LOGIN && (status == 401 || status == 403) -> AuthError.InvalidCredentials
        // Any 5xx (e.g. 500 INTERNAL_ERROR) is a server problem, on every endpoint. The backend
        // currently answers wrong login credentials with 500 too; that is a backend bug and the
        // student sees "server problem" until it returns 401.
        status >= 500 -> AuthError.Server
        status == 400 && code == CODE_VALIDATION ->
            AuthError.Validation(field = fieldOf(body?.message), message = body?.message)
        status == 409 || "EXISTS" in code || "DUPLICATE" in code || "CONFLICT" in code ->
            AuthError.EmailAlreadyUsed
        else -> AuthError.Unknown
    }
}

/** Validation messages look like `email: must be a well-formed email address; password: ...`. */
private fun fieldOf(message: String?): AuthField? =
    when (message?.substringBefore(':', missingDelimiterValue = "")?.trim()) {
        "email" -> AuthField.EMAIL
        "password" -> AuthField.PASSWORD
        "fullName" -> AuthField.FULL_NAME
        "teacherId" -> AuthField.TEACHER_ID
        else -> null
    }
