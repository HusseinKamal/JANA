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

    override suspend fun getTeacherBranding(teacherId: String): AuthResult<TeacherBranding> {
        val trimmed = teacherId.trim()
        return try {
            val dto = brandingApi.getBranding(trimmed)
            AuthResult.Success(dto.toDomain())
        } catch (e: Throwable) {
            val error = e.toAuthError(AuthCall.BRANDING)
            AuthResult.Failure(error)
        }
    }

    override suspend fun login(
        email: String,
        password: String,
        teacher: TeacherBranding,
    ): AuthResult<AuthSession> {
        val request = LoginRequestDto(
            email = email.trim(),
            password = password,
            teacherId = teacher.teacherId.trim(),
        )
        return try {
            val response = authApi.login(request)
            AuthResult.Success(startSession(response, teacher))
        } catch (e: Throwable) {
            val error = e.toAuthError(AuthCall.LOGIN)
            AuthResult.Failure(error)
        }
    }

    override suspend fun register(
        fullName: String,
        email: String,
        password: String,
        teacher: TeacherBranding,
    ): AuthResult<AuthSession> {
        val trimmedTeacherId = teacher.teacherId.trim()
        val validTeacherId = trimmedTeacherId.takeIf { it.isNotBlank() && it.length == 36 && it.contains("-") }
        val request = RegisterRequestDto(
            email = email.trim(),
            fullName = fullName.trim(),
            password = password,
            role = "STUDENT",
            teacherId = validTeacherId,
        )
        return try {
            val response = authApi.register(request)
            AuthResult.Success(startSession(response, teacher))
        } catch (e: Throwable) {
            val error = e.toAuthError(AuthCall.REGISTER)
            AuthResult.Failure(error)
        }
    }

    override suspend fun logout(): AuthResult<Unit> {
        val refreshToken = sessionManager.activeSession.value?.refreshToken
        if (refreshToken != null) {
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
