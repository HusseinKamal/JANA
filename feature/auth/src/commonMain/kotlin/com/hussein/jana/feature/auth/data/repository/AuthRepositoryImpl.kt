package com.hussein.jana.feature.auth.data.repository

import com.hussein.jana.core.session.SessionManager
import com.hussein.jana.feature.auth.data.mapper.AuthCall
import com.hussein.jana.feature.auth.data.mapper.toAuthError
import com.hussein.jana.feature.auth.data.mapper.toAuthSession
import com.hussein.jana.feature.auth.data.mapper.toDomain
import com.hussein.jana.feature.auth.data.mapper.toSessionAccount
import com.hussein.jana.feature.auth.data.remote.AuthApi
import com.hussein.jana.feature.auth.data.remote.TeacherBrandingApi
import com.hussein.jana.feature.auth.data.remote.dto.AuthResponseDto
import com.hussein.jana.feature.auth.data.remote.dto.LoginRequestDto
import com.hussein.jana.feature.auth.data.remote.dto.LogoutRequestDto
import com.hussein.jana.feature.auth.data.remote.dto.RefreshRequestDto
import com.hussein.jana.feature.auth.data.remote.dto.RegisterRequestDto
import com.hussein.jana.feature.auth.domain.model.AuthError
import com.hussein.jana.feature.auth.domain.model.AuthResult
import com.hussein.jana.feature.auth.domain.model.AuthSession
import com.hussein.jana.feature.auth.domain.model.TeacherBranding
import com.hussein.jana.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException

class AuthRepositoryImpl(
    private val authApi: AuthApi,
    private val brandingApi: TeacherBrandingApi,
    private val sessionManager: SessionManager,
) : AuthRepository {

    override suspend fun getTeacherBranding(teacherId: String): AuthResult<TeacherBranding> =
        call(AuthCall.BRANDING) { brandingApi.getBranding(teacherId).toDomain() }

    override suspend fun login(
        email: String,
        password: String,
        teacher: TeacherBranding,
    ): AuthResult<AuthSession> = call(AuthCall.LOGIN) {
        startSession(authApi.login(LoginRequestDto(email = email, password = password)), teacher)
    }

    override suspend fun register(
        fullName: String,
        email: String,
        password: String,
        teacher: TeacherBranding,
    ): AuthResult<AuthSession> = call(AuthCall.REGISTER) {
        val request = RegisterRequestDto(
            email = email,
            fullName = fullName,
            password = password,
            teacherId = teacher.teacherId,
        )
        startSession(authApi.register(request), teacher)
    }

    override suspend fun logout(): AuthResult<Unit> {
        val refreshToken = sessionManager.activeSession.value?.refreshToken
        if (refreshToken != null) {
            // Best effort: the local session is cleared even if the server can't be reached.
            try {
                authApi.logout(LogoutRequestDto(refreshToken))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
        sessionManager.clearActiveSession()
        authApi.clearCachedTokens()
        return AuthResult.Success(Unit)
    }

    override suspend fun refreshSession(): AuthResult<Unit> {
        val refreshToken = sessionManager.activeSession.value?.refreshToken
            ?: return AuthResult.Failure(AuthError.InvalidCredentials)
        return call(AuthCall.REFRESH) {
            val response = authApi.refresh(RefreshRequestDto(refreshToken))
            sessionManager.updateTokens(response.accessToken, response.refreshToken)
            authApi.clearCachedTokens()
        }
    }

    override suspend fun lastTeacherId(): String? = sessionManager.lastTeacherId()

    private suspend fun startSession(response: AuthResponseDto, teacher: TeacherBranding): AuthSession {
        sessionManager.saveSession(response.toSessionAccount(teacher))
        sessionManager.setLastTeacherId(teacher.teacherId)
        authApi.clearCachedTokens()
        return response.toAuthSession(teacher)
    }

    private suspend fun <T> call(call: AuthCall, block: suspend () -> T): AuthResult<T> =
        try {
            AuthResult.Success(block())
        } catch (e: Throwable) {
            AuthResult.Failure(e.toAuthError(call))
        }
}
