package com.hussein.jana.feature.auth.domain.model

data class AuthUser(
    val id: String,
    val email: String,
    val fullName: String?,
    val avatarUrl: String?,
    val role: String,
    val status: String,
    val emailVerified: Boolean,
    val profileComplete: Boolean,
)
