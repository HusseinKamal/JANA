package com.hussein.jana.feature.home.tabs.live.presentation

import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.live_cancel_error_forbidden
import com.hussein.jana.core.designsystem.live_cancel_error_not_found
import com.hussein.jana.core.designsystem.live_cancel_error_rejected
import com.hussein.jana.core.designsystem.live_error_network
import com.hussein.jana.core.designsystem.live_error_server
import com.hussein.jana.core.designsystem.live_error_unknown
import com.hussein.jana.core.designsystem.live_error_zoom_forbidden
import com.hussein.jana.core.designsystem.live_error_zoom_not_found
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveError
import org.jetbrains.compose.resources.StringResource

/**
 * Typed error to string resource. Forbidden/NotFound/Rejected read differently when joining Zoom
 * ([forZoomJoin]) or cancelling a booking ([forCancel]).
 */
fun liveErrorRes(
    error: Throwable?,
    forZoomJoin: Boolean = false,
    forCancel: Boolean = false,
): StringResource = when (error) {
    LiveError.Network -> Res.string.live_error_network
    LiveError.Server -> Res.string.live_error_server
    LiveError.Forbidden -> when {
        forZoomJoin -> Res.string.live_error_zoom_forbidden
        forCancel -> Res.string.live_cancel_error_forbidden
        else -> Res.string.live_error_unknown
    }
    LiveError.NotFound -> when {
        forZoomJoin -> Res.string.live_error_zoom_not_found
        forCancel -> Res.string.live_cancel_error_not_found
        else -> Res.string.live_error_unknown
    }
    LiveError.Rejected ->
        if (forCancel) Res.string.live_cancel_error_rejected else Res.string.live_error_unknown
    else -> Res.string.live_error_unknown
}
