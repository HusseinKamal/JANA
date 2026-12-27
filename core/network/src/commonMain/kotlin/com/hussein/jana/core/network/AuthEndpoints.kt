package com.hussein.jana.core.network

/**
 * Backend auth paths, exactly as published in Swagger (`/v3/api-docs`), and the set of
 * endpoints that must not carry a bearer token.
 *
 * Paths are absolute from the server root and include `/api/v1`. [ApiConfig.BASE_URL] is the
 * server root only (e.g. `http://10.0.2.2:8080`). Do not put `/api/v1` in the base URL: Ktor's
 * `defaultRequest` replaces the base path for any request path starting with `/`, so
 * `/branding/{id}` used to hit `http://host:8080/branding/{id}` (401/500) instead of
 * `/api/v1/branding/{id}`.
 */
object AuthEndpoints {
    private const val API = "/api/v1"

    const val LOGIN = "$API/auth/login"
    const val REGISTER = "$API/auth/register"
    const val REFRESH = "$API/auth/refresh"
    const val LOGOUT = "$API/auth/logout"
    const val FORGOT_PASSWORD = "$API/auth/forgot-password"
    const val RESET_PASSWORD = "$API/auth/reset-password"

    /** `GET /api/v1/branding/{teacherId}` (public). */
    const val BRANDING_PREFIX = "$API/branding/"

    /** True for endpoints that are called without a session. [LOGOUT] is authenticated. */
    fun isPublicPath(path: String): Boolean =
        path.endsWith(LOGIN) || path.endsWith(REGISTER) ||
            path.endsWith(REFRESH) || path.endsWith(FORGOT_PASSWORD) ||
            path.endsWith(RESET_PASSWORD) || path.contains(BRANDING_PREFIX)
}
