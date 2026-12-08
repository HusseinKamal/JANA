package com.hussein.jana.core.network

/** Backend auth paths and the set of endpoints that must not carry a bearer token. */
object AuthEndpoints {
    const val LOGIN = "/api/v1/auth/login"
    const val REGISTER = "/api/v1/auth/register"
    const val REFRESH = "/api/v1/auth/refresh"
    const val LOGOUT = "/api/v1/auth/logout"
    const val FORGOT_PASSWORD = "/api/v1/auth/forgot-password"
    const val RESET_PASSWORD = "/api/v1/auth/reset-password"
    const val BRANDING_PREFIX = "/api/v1/branding/"

    private val publicPaths = setOf(LOGIN, REGISTER, REFRESH, FORGOT_PASSWORD, RESET_PASSWORD)

    /** True for endpoints that are called without a session. [LOGOUT] is authenticated. */
    fun isPublicPath(path: String): Boolean =
        path in publicPaths || path.startsWith(BRANDING_PREFIX)
}
