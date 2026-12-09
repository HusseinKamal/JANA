package com.hussein.jana.core.network

/** Backend auth paths and the set of endpoints that must not carry a bearer token. */
object AuthEndpoints {
    const val LOGIN = "/auth/login"
    const val REGISTER = "/auth/register"
    const val REFRESH = "/auth/refresh"
    const val LOGOUT = "/auth/logout"
    const val FORGOT_PASSWORD = "/auth/forgot-password"
    const val RESET_PASSWORD = "/auth/reset-password"
    const val BRANDING_PREFIX = "/branding/"

    /** True for endpoints that are called without a session. [LOGOUT] is authenticated. */
    fun isPublicPath(path: String): Boolean =
        path.contains("/auth/login") || path.contains("/auth/register") ||
        path.contains("/auth/refresh") || path.contains("/auth/forgot-password") ||
        path.contains("/auth/reset-password") || path.contains("/branding/")
}
