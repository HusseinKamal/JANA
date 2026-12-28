package com.hussein.jana.feature.home.topbar.data.remote

import com.hussein.jana.core.network.ApiEndpoints
import com.hussein.jana.feature.home.topbar.data.remote.dto.StudentProfileDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get

/** Throws Ktor exceptions on non-2xx (the client uses expectSuccess = true). */
class StudentProfileApi(private val httpClient: HttpClient) {

    suspend fun getMyProfile(): StudentProfileDto =
        httpClient.get(ApiEndpoints.MY_STUDENT_PROFILE).body()
}