package com.hussein.jana.feature.home.credits.data.remote.dto

import kotlinx.serialization.Serializable

/** `SubscriptionResponse` from `GET /api/v1/subscriptions/me`. */
@Serializable
data class SubscriptionDto(
    val id: String = "",
    val planId: String = "",
    val planName: String = "",
    val startAt: String? = null,
    val endAt: String? = null,
    /** ACTIVE | EXPIRED | CANCELLED */
    val status: String = "",
    val remainingCredits: Int = 0,
    val totalCredits: Int = 0,
    val daysRemaining: Long = 0,
)
