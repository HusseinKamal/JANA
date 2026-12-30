package com.hussein.jana.feature.home.tabs.teacher.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class TeacherProfileDto(
    val id: String,
    val teacherCode: String = "",
    val fullName: String? = null,
    val profileImage: String? = null,
    val bio: String? = null,
    val qualifications: String? = null,
    val experienceYears: Int? = null,
    val averageRating: Double? = null,
    val reviewCount: Int? = null,
    val subjects: List<TeacherSubjectDto> = emptyList(),
)

@Serializable
data class TeacherSubjectDto(
    val id: String,
    val name: String = "",
)

@Serializable
data class BrandingDto(
    val id: String,
    val teacherId: String,
    val teacherCode: String? = null,
    val displayName: String? = null,
    val tagline: String? = null,
    val logoUrl: String? = null,
    val bannerUrl: String? = null,
    val primaryColor: String? = null,
    val secondaryColor: String? = null,
    val aboutHtml: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
)

@Serializable
data class TeacherCoursePageDto(
    val content: List<TeacherCourseDto> = emptyList(),
    val totalElements: Long = 0,
)

@Serializable
data class TeacherCourseDto(
    val id: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val price: Double? = null,
    val currency: String? = null,
    val level: String? = null,
    val isPublished: Boolean = true,
)

@Serializable
data class SubscriptionPlanDto(
    val id: String,
    val name: String,
    val price: Double? = null,
    val currency: String? = null,
    val durationDays: Int? = null,
    val lessonCredits: Int? = null,
)

@Serializable
data class StudentSubscriptionDto(
    val status: String? = null,
    val endAt: String? = null,
    val remainingCredits: Int? = null,
    val planId: String? = null,
    val planName: String? = null,
)

@Serializable
data class CreateSubscriptionRequest(
    val planId: String,
)

@Serializable
data class PaymentCheckoutResponseDto(
    val id: String,
    val checkoutUrl: String? = null,
    val amount: Double? = null,
    val currencyCode: String? = null,
)

@Serializable
data class ConversationDto(
    val id: String,
    val teacherId: String? = null,
    val studentId: String? = null,
    val lastMessage: String? = null,
    val updatedAt: String? = null,
)

@Serializable
data class CreateConversationRequest(
    val teacherId: String,
)

@Serializable
data class MessageDto(
    val id: String,
    val content: String? = null,
    val text: String? = null,
    val sentAt: String? = null,
    val createdAt: String? = null,
    val sentAtMs: Long? = null,
    val isFromStudent: Boolean? = null,
    val senderRole: String? = null,
    val isRead: Boolean = false,
) {
    val effectiveText: String get() = content ?: text ?: ""
}

@Serializable
data class MessagePageDto(
    val content: List<MessageDto> = emptyList(),
    val messages: List<MessageDto> = emptyList(),
)

@Serializable
data class SendMessageRequest(
    val content: String,
)
