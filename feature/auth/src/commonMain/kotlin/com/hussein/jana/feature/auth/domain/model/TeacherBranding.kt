package com.hussein.jana.feature.auth.domain.model

/** Public branding of a teacher platform. Its existence confirms the teacher ID is real. */
data class TeacherBranding(
    val id: String,
    /** The teacher's UUID, sent to the backend on login and register. */
    val teacherId: String,
    val displayName: String?,
    val tagline: String?,
    val logoUrl: String?,
    val bannerUrl: String?,
    val primaryColor: String?,
    val secondaryColor: String?,
    /** The short 4-character code students type to find this teacher's platform. */
    val teacherCode: String? = null,
)
