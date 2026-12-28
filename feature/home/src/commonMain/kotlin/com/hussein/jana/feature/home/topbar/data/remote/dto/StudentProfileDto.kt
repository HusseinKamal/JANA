package com.hussein.jana.feature.home.topbar.data.remote.dto

import kotlinx.serialization.Serializable

/** `StudentProfileResponse` from `GET /api/v1/students/me`; only the fields used here. */
@Serializable
data class StudentProfileDto(
    val userId: String = "",
    val email: String = "",
    val fullName: String? = null,
    val avatarUrl: String? = null,
    val profileImage: String? = null,
)