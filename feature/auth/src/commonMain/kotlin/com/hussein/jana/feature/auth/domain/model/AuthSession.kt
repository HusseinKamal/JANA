package com.hussein.jana.feature.auth.domain.model

/** Result of a successful login or register. Tokens stay in the data layer. */
data class AuthSession(
    val teacher: TeacherBranding,
    val user: AuthUser,
    val isNewUser: Boolean,
)
