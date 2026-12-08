package com.hussein.jana.feature.auth.domain.repository

import com.hussein.jana.feature.auth.domain.model.AuthResponse

interface AuthRepository {
    suspend fun login(
        email: String,
        password: String,
        platformCode: String,
        rememberMe: Boolean = false,
    ): Result<AuthResponse>

    suspend fun register(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        platformCode: String,
    ): Result<AuthResponse>
}
