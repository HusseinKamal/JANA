package com.hussein.jana.feature.auth.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * OpenAPI `LoginRequest` plus [teacherId], so a student signs in to one specific teacher
 * platform. The current backend schema has only email + password and ignores unknown JSON
 * fields; it must start enforcing teacherId (reject a student who doesn't belong to that
 * teacher) for platform-scoped login to be guaranteed server-side.
 */
@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String,
    val teacherId: String? = null,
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
