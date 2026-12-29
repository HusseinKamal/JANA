package com.hussein.jana.feature.home.tabs.live.domain.model

/** Typed failure of a Live-tab backend call. The screen resolves each one to a string resource. */
sealed class LiveError(message: String) : Exception(message) {
    /** 401 that survived the token refresh. The global session-expired flow takes over. */
    data object Unauthorized : LiveError("Unauthorized")
    /** 403, e.g. the student is not booked on the lesson. */
    data object Forbidden : LiveError("Forbidden")
    /** 400, 409 or 422: the server's rules refuse the request, e.g. a lesson that cannot be cancelled any more. */
    data object Rejected : LiveError("Rejected")

    /** 404, e.g. no Zoom meeting exists for the lesson yet. */
    data object NotFound : LiveError("Not found")
    /** No connection, timeout or I/O failure. */
    data object Network : LiveError("Network")
    /** Any 5xx. */
    data object Server : LiveError("Server")
    data object Unknown : LiveError("Unknown")
}
