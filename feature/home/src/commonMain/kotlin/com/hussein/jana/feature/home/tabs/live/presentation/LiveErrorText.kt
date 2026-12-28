package com.hussein.jana.feature.home.tabs.live.presentation

import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.live_error_network
import com.hussein.jana.core.designsystem.live_error_server
import com.hussein.jana.core.designsystem.live_error_unknown
import com.hussein.jana.core.designsystem.live_error_zoom_forbidden
import com.hussein.jana.core.designsystem.live_error_zoom_not_found
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveError
import org.jetbrains.compose.resources.StringResource

/** Typed error to string resource. Forbidden/NotFound read differently when joining Zoom. */
fun liveErrorRes(error: Throwable?, forZoomJoin: Boolean = false): StringResource = when (error) {
    LiveError.Network -> Res.string.live_error_network
    LiveError.Server -> Res.string.live_error_server
    LiveError.Forbidden ->
        if (forZoomJoin) Res.string.live_error_zoom_forbidden else Res.string.live_error_unknown
    LiveError.NotFound ->
        if (forZoomJoin) Res.string.live_error_zoom_not_found else Res.string.live_error_unknown
    else -> Res.string.live_error_unknown
}
