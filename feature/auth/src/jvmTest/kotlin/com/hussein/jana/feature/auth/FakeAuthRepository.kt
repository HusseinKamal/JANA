package com.hussein.jana.feature.auth

import com.hussein.jana.feature.auth.domain.model.AuthResult
import com.hussein.jana.feature.auth.domain.model.AuthSession
import com.hussein.jana.feature.auth.domain.model.AuthUser
import com.hussein.jana.feature.auth.domain.model.TeacherBranding
import com.hussein.jana.feature.auth.domain.repository.AuthRepository

/** In-memory [AuthRepository]. Each call returns the configured result (success by default). */
class FakeAuthRepository(
    var brandingResult: AuthResult<TeacherBranding>? = null,
    var loginResult: AuthResult<AuthSession>? = null,
    var registerResult: AuthResult<AuthSession>? = null,
    var logoutResult: AuthResult<Unit> = AuthResult.Success(Unit),
    var refreshResult: AuthResult<Unit> = AuthResult.Success(Unit),
    var storedLastTeacherId: String? = null,
) : AuthRepository {

    var brandingCalls = 0
        private set
    var lastLoginEmail: String? = null
        private set
    var lastRegisterFullName: String? = null
        private set

    override suspend fun getTeacherBranding(teacherId: String): AuthResult<TeacherBranding> {
        brandingCalls++
        return brandingResult ?: AuthResult.Success(branding(teacherId))
    }

    override suspend fun login(
        email: String,
        password: String,
        teacher: TeacherBranding,
    ): AuthResult<AuthSession> {
        lastLoginEmail = email
        return loginResult ?: AuthResult.Success(session(teacher, email, fullName = null))
    }

    override suspend fun register(
        fullName: String,
        email: String,
        password: String,
        teacher: TeacherBranding,
    ): AuthResult<AuthSession> {
        lastRegisterFullName = fullName
        return registerResult ?: AuthResult.Success(session(teacher, email, fullName))
    }

    override suspend fun logout(): AuthResult<Unit> = logoutResult

    override suspend fun refreshSession(): AuthResult<Unit> = refreshResult

    override suspend fun lastTeacherId(): String? = storedLastTeacherId

    private fun branding(teacherId: String) = TeacherBranding(
        id = "branding-$teacherId",
        teacherId = teacherId,
        displayName = "Test Teacher",
        tagline = null,
        logoUrl = null,
        bannerUrl = null,
        primaryColor = null,
        secondaryColor = null,
    )

    private fun session(teacher: TeacherBranding, email: String, fullName: String?) = AuthSession(
        teacher = teacher,
        user = AuthUser(
            id = "mock_user_id",
            email = email,
            fullName = fullName,
            avatarUrl = null,
            role = "STUDENT",
            status = "ACTIVE",
            emailVerified = false,
            profileComplete = false,
        ),
        isNewUser = fullName != null,
    )
}
