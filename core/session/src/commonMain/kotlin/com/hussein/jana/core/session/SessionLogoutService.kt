package com.hussein.jana.core.session

/**
 * Ends the active session: revokes the refresh token on the server (best effort) and clears
 * local credentials. Lets features such as profile log out without depending on feature:auth.
 */
interface SessionLogoutService {
    suspend fun logout()
}
