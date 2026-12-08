package com.hussein.jana.core.network

import kotlinx.serialization.Serializable

@Serializable
data class RefreshTokenRequestDto(val refreshToken: String)

@Serializable
data class RefreshTokenResponseDto(
    val accessToken: String,
    val refreshToken: String,
)
