package com.hussein.jana.core.network

/**
 * Token source used by the HTTP client's bearer auth. Implemented by the session layer so
 * core:network does not depend on how or where tokens are persisted.
 */
interface BearerTokenStore {
    suspend fun accessToken(): String?
    suspend fun refreshToken(): String?
    suspend fun saveRefreshedTokens(accessToken: String, refreshToken: String)

    /** Called when the server rejects the refresh token; the session must be ended. */
    suspend fun onRefreshFailed()
}
