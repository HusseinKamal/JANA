package com.hussein.jana.feature.home.activeteacher.data.remote

import com.hussein.jana.core.network.ApiEndpoints
import com.hussein.jana.feature.home.activeteacher.data.remote.dto.EnrolledTeacherDto
import com.hussein.jana.feature.home.activeteacher.data.remote.dto.TeacherPublicDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get

/** Throws Ktor exceptions on non-2xx (the client uses expectSuccess = true). */
class ActiveTeacherApi(private val httpClient: HttpClient) {
    suspend fun getEnrolledTeachers(): List<EnrolledTeacherDto> =
        httpClient.get(ApiEndpoints.ENROLLED_TEACHERS).body()

    suspend fun getTeacher(teacherProfileId: String): TeacherPublicDto =
        httpClient.get(ApiEndpoints.teacher(teacherProfileId)).body()
}
