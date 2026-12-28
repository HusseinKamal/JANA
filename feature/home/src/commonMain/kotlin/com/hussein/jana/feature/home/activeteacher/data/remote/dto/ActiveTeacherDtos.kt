package com.hussein.jana.feature.home.activeteacher.data.remote.dto

import kotlinx.serialization.Serializable

/** `EnrolledTeacherDto` from `GET /enrollment/teachers`. */
@Serializable
data class EnrolledTeacherDto(
    val enrollmentId: String? = null,
    val teacherProfileId: String,
    val teacherCode: String = "",
    val teacherUserId: String? = null,
    val fullName: String? = null,
    val profileImage: String? = null,
    val averageRating: Double? = null,
    val enrolledAt: String? = null,
    val branding: TeacherBrandingSummaryDto? = null,
)

@Serializable
data class TeacherBrandingSummaryDto(
    val displayName: String? = null,
    val tagline: String? = null,
    val logoUrl: String? = null,
    val primaryColor: String? = null,
)

/** `TeacherPublicResponse` from `GET /teachers/{id}`; only the fields used here. */
@Serializable
data class TeacherPublicDto(
    val id: String,
    val teacherCode: String = "",
    val fullName: String? = null,
    val subjects: List<SubjectSummaryDto> = emptyList(),
)

/** `SubjectSummary`. */
@Serializable
data class SubjectSummaryDto(
    val id: String,
    val name: String = "",
    val imageUrl: String? = null,
)
