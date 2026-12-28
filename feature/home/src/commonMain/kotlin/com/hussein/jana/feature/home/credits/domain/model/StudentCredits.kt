package com.hussein.jana.feature.home.credits.domain.model

/** The student's lesson credits on the active teacher's subscription plan. */
data class StudentCredits(
    val remaining: Int,
    val total: Int,
    val daysRemaining: Long,
    val planName: String,
    /** True only while the subscription status is ACTIVE (not EXPIRED or CANCELLED). */
    val isActive: Boolean,
)
