package com.hussein.jana.feature.auth.data.remote.dto

import kotlinx.serialization.Serializable

/** Backend error body, e.g. `{"code":"NOT_FOUND","message":"...","timestamp":...}`. */
@Serializable
data class ApiErrorDto(
    val code: String? = null,
    val message: String? = null,
    val timestamp: Long? = null,
)
