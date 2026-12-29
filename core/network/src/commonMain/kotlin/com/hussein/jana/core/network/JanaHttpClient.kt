package com.hussein.jana.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.AuthCircuitBreaker
import io.ktor.client.plugins.auth.authProvider
import io.ktor.client.plugins.auth.providers.BearerAuthProvider
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.HttpRequestPipeline
import io.ktor.client.statement.request
import io.ktor.http.HttpHeaders
import io.ktor.http.encodedPath
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Shared HTTP client. Authenticated requests carry `Authorization: Bearer <access>` from
 * [tokenStore]. Tokens are refreshed by [refresher] in two ways: before a call, when the access
 * token has expired (pre-flight), and after a 401 (the call is retried once). If the server
 * rejects the refresh token, [BearerTokenStore.onRefreshFailed] ends the session; offline or
 * server errors during refresh keep it, so the student is not logged out by an outage.
 */
fun createHttpClient(
    tokenStore: BearerTokenStore,
    refresher: TokenRefresher,
): HttpClient = HttpClient(provideHttpClientEngine()) {
    expectSuccess = true

    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
            isLenient = true
            encodeDefaults = true
        })
    }

    // Full request/response logging (method, URL, headers, body, status) for every API call.
    // Enabled only for local/dev backends (plain http://); release builds use https and log nothing.
    if (ApiConfig.isHttpLoggingEnabled) {
        install(Logging) {
            level = LogLevel.ALL
            logger = JanaHttpLogger
            // Shown as "Authorization: Bearer <token hidden>" so the log makes clear that a token
            // WAS sent (the dev-only curl line below it carries the real value).
            sanitizeHeader("Bearer <token hidden>") { header -> header == HttpHeaders.Authorization }
        }
    }

    install(HttpTimeout) {
        connectTimeoutMillis = ApiConfig.CONNECT_TIMEOUT_MS
        socketTimeoutMillis = ApiConfig.SOCKET_TIMEOUT_MS
        requestTimeoutMillis = ApiConfig.REQUEST_TIMEOUT_MS
    }

    install(Auth) {
        bearer {
            loadTokens {
                val access = tokenStore.accessToken() ?: return@loadTokens null
                BearerTokens(access, tokenStore.refreshToken())
            }
            sendWithoutRequest { request ->
                val isPublic = AuthEndpoints.isPublicPath(request.url.encodedPath)
                // A 401 from a public endpoint (e.g. wrong password on login) is a final answer:
                // stop the Auth plugin from retrying it with a bearer token.
                if (isPublic) request.attributes.put(AuthCircuitBreaker, Unit)
                !isPublic
            }
            refreshTokens {
                if (AuthEndpoints.isPublicPath(response.request.url.encodedPath)) return@refreshTokens null
                // One shared, locked refresh that always uses the newest stored refresh token
                // (the backend rotates them). Server errors and offline keep the session.
                refresher.refreshAfterUnauthorized(staleAccessToken = oldTokens?.accessToken)
            }
        }
    }

    defaultRequest {
        url(ApiConfig.BASE_URL)
    }
}.also { client ->
    refresher.attach(client)
    // The request/response/curl logs below show the final request, after any token refresh.
    // Full copy-pasteable curl per request (dev backends only).
    if (ApiConfig.isHttpLoggingEnabled) client.installCurlLogging(tokenStore)
    client.installPreflightRefresh(refresher)
}

/**
 * Before every protected call, refresh the access token if it has expired (or is about to), so the
 * call goes out with a valid token instead of failing with 401 first. The 401 path in the Auth
 * plugin stays as the safety net (token revoked, clock skew, unreadable token).
 *
 * Runs in the `Before` phase of the request pipeline. The Auth plugin attaches the bearer header
 * later (phase `State`), so it then reads the freshly refreshed token. A check at the send stage
 * would be too late: the header would already hold the old token.
 */
private fun HttpClient.installPreflightRefresh(refresher: TokenRefresher) {
    requestPipeline.intercept(HttpRequestPipeline.Before) {
        // The refresh call itself is a public path, so this cannot recurse.
        if (!AuthEndpoints.isPublicPath(context.url.encodedPath)) refresher.ensureFresh()
    }
}

/**
 * Drops the bearer tokens cached by the Auth plugin so the next request reloads them from
 * [BearerTokenStore]. Call after login, account switch, or logout.
 */
fun HttpClient.clearBearerTokenCache() {
    authProvider<BearerAuthProvider>()?.clearToken()
}
