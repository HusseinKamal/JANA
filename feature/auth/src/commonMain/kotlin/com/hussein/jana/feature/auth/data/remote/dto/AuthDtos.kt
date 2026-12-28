package com.hussein.jana.feature.auth.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Login body: `email`, `password` and the student's [teacherCode] (the 4-character teacher
 * code), e.g. `{"email":"…","password":"…","teacherCode":"QSBT"}`.
 *
 * Swagger's `LoginRequest` still lists only email + password; the backend accepts the extra
 * `teacherCode` field (verified). Note: logging in twice with the same account inside one
 * second makes the backend answer 500 (duplicate token); that is a backend bug, not a bad body.
 */
@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String,
    val teacherCode: String? = null,
)

/** OpenAPI `RegisterRequest`. The app only registers students. */
@Serializable
data class RegisterRequestDto(
    val email: String,
    val fullName: String,
    val password: String,
    val role: String = "STUDENT",
    val teacherId: String? = null,
)

/** OpenAPI `RefreshRequest`, also the body of logout. */
@Serializable
data class LogoutRequestDto(
    val refreshToken: String,
)

/** OpenAPI `RefreshRequest`. */
@Serializable
data class RefreshRequestDto(
    val refreshToken: String,
)

/** OpenAPI `AuthResponse`. */
@Serializable
data class AuthResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val user: UserSummaryDto,
    val isNewUser: Boolean = false,
)

/** OpenAPI `UserSummary`. */
@Serializable
data class UserSummaryDto(
    val id: String,
    val email: String,
    val fullName: String? = null,
    val avatarUrl: String? = null,
    val role: String,
    val status: String = "ACTIVE",
    val emailVerified: Boolean = false,
    val profileComplete: Boolean = false,
)
