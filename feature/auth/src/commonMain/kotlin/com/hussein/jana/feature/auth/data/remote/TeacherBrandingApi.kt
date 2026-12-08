package com.hussein.jana.feature.auth.data.remote

import com.hussein.jana.core.network.AuthEndpoints
import com.hussein.jana.feature.auth.data.remote.dto.BrandingDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get

/** Public teacher branding. Used to confirm a teacher ID before login and register. */
class TeacherBrandingApi(private val httpClient: HttpClient) {

    suspend fun getBranding(teacherId: String): BrandingDto =
        httpClient.get("${AuthEndpoints.BRANDING_PREFIX}$teacherId").body()
}
