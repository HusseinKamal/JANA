package com.hussein.jana.core.session.model

import kotlinx.serialization.Serializable

/** One signed-in student account on one teacher platform, persisted encrypted in SecureStorage. */
@Serializable
data class SessionAccount(
    val accountId: String,
    val teacher: SessionTeacher,
    val user: SessionUser,
    val accessToken: String,
    val refreshToken: String,
)

@Serializable
data class SessionTeacher(
    val teacherId: String,
    val displayName: String? = null,
    val logoUrl: String? = null,
    val primaryColor: String? = null,
    val secondaryColor: String? = null,
)

@Serializable
data class SessionUser(
    val id: String,
    val email: String,
    val fullName: String? = null,
    val avatarUrl: String? = null,
    val emailVerified: Boolean,
    val profileComplete: Boolean,
)

fun accountIdOf(teacherId: String, userId: String): String = "$teacherId:$userId"
