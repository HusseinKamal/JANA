package com.hussein.jana.feature.auth.data.remote

import com.hussein.jana.core.network.AuthEndpoints
import com.hussein.jana.core.network.clearBearerTokenCache
import com.hussein.jana.feature.auth.data.remote.dto.AuthResponseDto
import com.hussein.jana.feature.auth.data.remote.dto.LoginRequestDto
import com.hussein.jana.feature.auth.data.remote.dto.LogoutRequestDto
import com.hussein.jana.feature.auth.data.remote.dto.RefreshRequestDto
import com.hussein.jana.feature.auth.data.remote.dto.RegisterRequestDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

/** Auth endpoints. Throws Ktor exceptions on non-2xx (the client uses expectSuccess = true). */
class AuthApi(private val httpClient: HttpClient) {

    suspend fun login(request: LoginRequestDto): AuthResponseDto =
        httpClient.post(AuthEndpoints.LOGIN) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()

    suspend fun register(request: RegisterRequestDto): AuthResponseDto =
        httpClient.post(AuthEndpoints.REGISTER) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()

    suspend fun refresh(request: RefreshRequestDto): AuthResponseDto =
        httpClient.post(AuthEndpoints.REFRESH) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()

    suspend fun logout(request: LogoutRequestDto) {
        httpClient.post(AuthEndpoints.LOGOUT) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    /** Drops the bearer tokens cached by the Ktor Auth plugin so the next call reloads them. */
    fun clearCachedTokens() = httpClient.clearBearerTokenCache()
}
