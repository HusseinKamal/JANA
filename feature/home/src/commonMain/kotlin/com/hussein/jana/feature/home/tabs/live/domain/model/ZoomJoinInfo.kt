package com.hussein.jana.feature.home.tabs.live.domain.model

/**
 * Credentials to join a lesson on Zoom. [meetingNumber] and [joinUrl] open the exact meeting in
 * the Zoom app (deep link, https fallback). [sdkSignature] and [sdkKey] are kept for a future
 * embedded Zoom SDK join.
 */
data class ZoomJoinInfo(
    val meetingId: String,
    val meetingNumber: Long,
    val joinUrl: String,
    val sdkSignature: String,
    val sdkKey: String,
)
