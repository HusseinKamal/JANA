package com.hussein.jana.feature.auth

import com.hussein.jana.core.datastore.TokenRepository
import com.hussein.jana.feature.auth.domain.model.AuthResponse
import com.hussein.jana.feature.auth.domain.repository.AuthRepository

class FakeAuthRepository(
    private val tokenRepository: TokenRepository,
    var shouldFail: Boolean = false,
) : AuthRepository {

    override suspend fun login(
        email: String,
        password: String,
        platformCode: String,
        rememberMe: Boolean,
    ): Result<AuthResponse> {
        if (shouldFail) {
            return Result.failure(Exception("Invalid credentials"))
        }
        tokenRepository.saveTokens("mock_access", "mock_refresh")
        tokenRepository.saveUserId("mock_user_id")
        return Result.success(
            AuthResponse(
                accessToken = "mock_access",
                refreshToken = "mock_refresh",
                userId = "mock_user_id",
                email = email,
                fullName = "Student User",
            )
        )
    }

    override suspend fun register(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        platformCode: String,
    ): Result<AuthResponse> {
        if (shouldFail) {
            return Result.failure(Exception("Registration failed"))
        }
        tokenRepository.saveTokens("mock_access", "mock_refresh")
        tokenRepository.saveUserId("mock_user_id")
        return Result.success(
            AuthResponse(
                accessToken = "mock_access",
                refreshToken = "mock_refresh",
                userId = "mock_user_id",
                email = email,
                fullName = fullName,
            )
        )
    }
}
