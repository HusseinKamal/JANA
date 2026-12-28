package com.hussein.jana.feature.home.tabs.live.domain.model

/**
 * Credentials to join a lesson on Zoom. Only [joinUrl] is used today (opened in the Zoom app or
 * browser); the SDK fields are kept for a future embedded Zoom SDK join.
 */
data class ZoomJoinInfo(
    val meetingId: String,
    val meetingNumber: Long,
    val joinUrl: String,
    val sdkSignature: String,
    val sdkKey: String,
)
