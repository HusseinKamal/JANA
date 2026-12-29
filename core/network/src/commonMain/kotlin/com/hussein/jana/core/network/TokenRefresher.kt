package com.hussein.jana.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Result of checking the session at app launch (see [TokenRefresher.ensureFresh]). */
enum class SessionFreshness {
    /** The access token is valid, or was just refreshed. */
    FRESH,

    /** A refresh was needed but the server could not be reached or failed; the session is kept. */
    KEPT,

    /** The server rejected the refresh token. The session was cleared; the student must log in. */
    EXPIRED,

    /** There is no saved session. */
    NO_SESSION,
}

/**
 * The only place that calls `POST /api/v1/auth/refresh`.
 *
 * The backend **rotates** refresh tokens: every refresh returns a new refresh token and revokes
 * the old one at once, so two refreshes at the same time would log the student out. All refreshes
 * therefore go through one lock and always use the newest stored refresh token. A caller that
 * waited for the lock and finds the access token already replaced simply reuses the new one.
 *
 * Callers:
 *  - the Ktor `Auth` plugin, after a 401 (reactive);
 *  - the pre-flight check before each protected call, and the app launch, when the access token
 *    has expired or is about to (proactive; saves the wasted 401 round trip).
 *
 * The session ends only when the server answers 400/401/403 to the refresh. Offline, timeouts and
 * 5xx keep the session, so a backend outage does not log the student out.
 */
class TokenRefresher(private val tokenStore: BearerTokenStore) {

    private val mutex = Mutex()
    private var client: HttpClient? = null
    private var lastProactiveAttemptMs = 0L

    internal fun attach(client: HttpClient) {
        this.client = client
    }

    // ── Proactive ────────────────────────────────────────────────────────────────

    /**
     * Refreshes the access token if it has expired or expires within [EXPIRY_LEEWAY_SECONDS].
     * Cheap when the token is still valid. Safe to call from many places at once.
     */
    suspend fun ensureFresh(): SessionFreshness {
        val access = tokenStore.accessToken() ?: return SessionFreshness.NO_SESSION
        if (!JwtExpiry.isExpiring(access, currentEpochMillis(), EXPIRY_LEEWAY_SECONDS)) {
            return SessionFreshness.FRESH
        }
        return mutex.withLock {
            val latest = tokenStore.accessToken() ?: return@withLock SessionFreshness.NO_SESSION
            val now = currentEpochMillis()
            // Another caller refreshed while we waited for the lock.
            if (!JwtExpiry.isExpiring(latest, now, EXPIRY_LEEWAY_SECONDS)) {
                return@withLock SessionFreshness.FRESH
            }
            // After a failed attempt, do not hammer the server (or loop if the device clock is
            // far ahead of the server's).
            if (now - lastProactiveAttemptMs < MIN_PROACTIVE_INTERVAL_MS) {
                return@withLock SessionFreshness.KEPT
            }
            lastProactiveAttemptMs = now
            when (refreshLocked(staleAccessToken = latest, resetPluginCache = true)) {
                is Outcome.Refreshed -> SessionFreshness.FRESH
                Outcome.Rejected, Outcome.NoSession -> SessionFreshness.EXPIRED
                Outcome.Unavailable -> SessionFreshness.KEPT
            }
        }
    }

    // ── Reactive (called by the Auth plugin after a 401) ─────────────────────────

    /** @param staleAccessToken the access token the failed request was sent with. */
    internal suspend fun refreshAfterUnauthorized(staleAccessToken: String?): BearerTokens? =
        mutex.withLock {
            (refreshLocked(staleAccessToken, resetPluginCache = false) as? Outcome.Refreshed)?.tokens
        }

    // ── Shared ───────────────────────────────────────────────────────────────────

    private sealed interface Outcome {
        data class Refreshed(val tokens: BearerTokens) : Outcome
        data object NoSession : Outcome
        data object Rejected : Outcome
        data object Unavailable : Outcome
    }

    /** Must be called with [mutex] held. */
    private suspend fun refreshLocked(staleAccessToken: String?, resetPluginCache: Boolean): Outcome {
        val access = tokenStore.accessToken()
        val refresh = tokenStore.refreshToken()

        // Someone already replaced the token this caller was using: reuse it, never rotate twice.
        if (access != null && staleAccessToken != null && access != staleAccessToken) {
            return Outcome.Refreshed(BearerTokens(access, refresh))
        }
        if (refresh == null) {
            // Only end a session that still exists; an already-cleared one was reported before.
            if (access != null) tokenStore.onRefreshFailed()
            return Outcome.NoSession
        }
        val http = client ?: return Outcome.Unavailable

        return try {
            val tokens = http.post(AuthEndpoints.REFRESH) {
                contentType(ContentType.Application.Json)
                setBody(RefreshTokenRequestDto(refresh))
            }.body<RefreshTokenResponseDto>()
            tokenStore.saveRefreshedTokens(tokens.accessToken, tokens.refreshToken)
            // Outside the Auth plugin's own refresh, make it reload the new tokens from the store.
            if (resetPluginCache) http.clearBearerTokenCache()
            Outcome.Refreshed(BearerTokens(tokens.accessToken, tokens.refreshToken))
        } catch (e: CancellationException) {
            throw e
        } catch (e: ResponseException) {
            when (e.response.status.value) {
                400, 401, 403 -> {
                    // The server says this refresh token is invalid, expired or revoked.
                    tokenStore.onRefreshFailed()
                    Outcome.Rejected
                }
                // 5xx and anything else is a server problem, not a reason to log the student out.
                else -> Outcome.Unavailable
            }
        } catch (e: Exception) {
            // Offline or timeout.
            Outcome.Unavailable
        }
    }

    private companion object {
        /** Refresh this long before the access token's `exp`. */
        const val EXPIRY_LEEWAY_SECONDS = 60L

        /** Minimum gap between proactive attempts. */
        const val MIN_PROACTIVE_INTERVAL_MS = 20_000L
    }
}
