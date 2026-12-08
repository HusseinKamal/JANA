package com.hussein.jana.feature.auth.domain.model

/** Public branding of a teacher platform. Its existence confirms the teacher ID is real. */
data class TeacherBranding(
    val id: String,
    val teacherId: String,
    val displayName: String?,
    val tagline: String?,
    val logoUrl: String?,
    val bannerUrl: String?,
    val primaryColor: String?,
    val secondaryColor: String?,
)
