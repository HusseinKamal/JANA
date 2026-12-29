package com.hussein.jana.feature.home.tabs.live.data.mapper

import com.hussein.jana.feature.home.tabs.live.domain.model.LiveError
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException

/**
 * Maps a failed backend call to a typed [LiveError]. Rethrows [CancellationException].
 *
 * A 401 reaching this point means the token refresh already failed; the shared client has then
 * ended the session, so the app's session-expired flow takes over and nothing navigates here.
 */
fun Throwable.toLiveError(): LiveError = when (this) {
    is CancellationException -> throw this
    is LiveError -> this
    is ResponseException -> when (val status = response.status.value) {
        401 -> LiveError.Unauthorized
        403 -> LiveError.Forbidden
        404 -> LiveError.NotFound
        400, 409, 422 -> LiveError.Rejected
        in 500..599 -> LiveError.Server
        else -> LiveError.Unknown
    }
    is HttpRequestTimeoutException,
    is ConnectTimeoutException,
    is SocketTimeoutException,
    is IOException -> LiveError.Network
    else -> LiveError.Unknown
}

/** Runs [block] and returns its value, or a failure holding the typed [LiveError]. */
inline fun <T> liveCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (t: Throwable) {
        Result.failure(t.toLiveError())
    }
