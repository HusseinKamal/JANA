package com.hussein.jana.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ResponseException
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
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.request
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

/**
 * Shared HTTP client. Authenticated requests carry `Authorization: Bearer <access>` from
 * [tokenStore]. On a 401 the client refreshes once via [AuthEndpoints.REFRESH] and retries;
 * if the server rejects the refresh token, [BearerTokenStore.onRefreshFailed] ends the session.
 * Network failures during refresh keep the session so the user is not logged out offline.
 */
fun createHttpClient(tokenStore: BearerTokenStore): HttpClient = HttpClient(provideHttpClientEngine()) {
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
            sanitizeHeader { header -> header == HttpHeaders.Authorization }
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
                val refresh = oldTokens?.refreshToken ?: tokenStore.refreshToken() ?: run {
                    tokenStore.onRefreshFailed()
                    return@refreshTokens null
                }
                try {
                    val tokens = client.post(AuthEndpoints.REFRESH) {
                        markAsRefreshTokenRequest()
                        contentType(ContentType.Application.Json)
                        setBody(RefreshTokenRequestDto(refresh))
                    }.body<RefreshTokenResponseDto>()
                    tokenStore.saveRefreshedTokens(tokens.accessToken, tokens.refreshToken)
                    BearerTokens(tokens.accessToken, tokens.refreshToken)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: ResponseException) {
                    tokenStore.onRefreshFailed()
                    null
                } catch (e: Exception) {
                    // Offline or timeout: keep the session; the original call fails with 401.
                    null
                }
            }
        }
    }

    defaultRequest {
        url(ApiConfig.BASE_URL)
    }
}.also { client ->
    // Full copy-pasteable curl per request (dev backends only).
    if (ApiConfig.isHttpLoggingEnabled) client.installCurlLogging(tokenStore)
}

/**
 * Drops the bearer tokens cached by the Auth plugin so the next request reloads them from
 * [BearerTokenStore]. Call after login, account switch, or logout.
 */
fun HttpClient.clearBearerTokenCache() {
    authProvider<BearerAuthProvider>()?.clearToken()
}
