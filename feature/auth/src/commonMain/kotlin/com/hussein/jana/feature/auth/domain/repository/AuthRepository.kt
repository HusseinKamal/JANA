package com.hussein.jana.feature.auth.domain.repository

import com.hussein.jana.feature.auth.domain.model.AuthResult
import com.hussein.jana.feature.auth.domain.model.AuthSession
import com.hussein.jana.feature.auth.domain.model.TeacherBranding

interface AuthRepository {
    suspend fun getTeacherBranding(teacherId: String): AuthResult<TeacherBranding>

    suspend fun login(email: String, password: String, teacher: TeacherBranding): AuthResult<AuthSession>

    suspend fun register(
        fullName: String,
        email: String,
        password: String,
        teacher: TeacherBranding,
    ): AuthResult<AuthSession>

    /** Revokes the refresh token (best effort) and always clears the local session. */
    suspend fun logout(): AuthResult<Unit>

    suspend fun refreshSession(): AuthResult<Unit>

    /** Teacher ID of the last successful sign-in, used to prefill the forms. */
    suspend fun lastTeacherId(): String?
}
