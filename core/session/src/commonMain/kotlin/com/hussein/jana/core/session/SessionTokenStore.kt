package com.hussein.jana.core.session

import com.hussein.jana.core.datastore.TokenRepository
import com.hussein.jana.core.network.BearerTokenStore

/** Bearer token source for the HTTP client, backed by the active session slot. */
class SessionTokenStore(
    private val tokenRepository: TokenRepository,
    private val sessionManager: SessionManager,
) : BearerTokenStore {

    override suspend fun accessToken(): String? = tokenRepository.getAccessToken()

    override suspend fun refreshToken(): String? = tokenRepository.getRefreshToken()

    override suspend fun saveRefreshedTokens(accessToken: String, refreshToken: String) {
        sessionManager.updateTokens(accessToken, refreshToken)
    }

    override suspend fun onRefreshFailed() {
        sessionManager.clearActiveSession()
        sessionManager.notifySessionExpired()
    }
}
