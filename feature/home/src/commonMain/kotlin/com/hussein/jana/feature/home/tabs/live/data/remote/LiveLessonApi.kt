package com.hussein.jana.feature.home.tabs.live.data.remote

import com.hussein.jana.core.network.ApiEndpoints
import com.hussein.jana.feature.home.tabs.live.data.remote.dto.BookingPageDto
import com.hussein.jana.feature.home.tabs.live.data.remote.dto.ExamSummaryDto
import com.hussein.jana.feature.home.tabs.live.data.remote.dto.LessonFileDto
import com.hussein.jana.feature.home.tabs.live.data.remote.dto.LessonResponseDto
import com.hussein.jana.feature.home.tabs.live.data.remote.dto.ZoomJoinDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post

/** Live-tab endpoints. Throws Ktor exceptions on non-2xx (the client uses expectSuccess = true). */
class LiveLessonApi(private val httpClient: HttpClient) {
    suspend fun getMyLessons(page: Int, size: Int): BookingPageDto =
        httpClient.get(ApiEndpoints.MY_LESSONS) {
            parameter("page", page)
            parameter("size", size)
        }.body()

    suspend fun getMyBookings(page: Int, size: Int): BookingPageDto =
        httpClient.get(ApiEndpoints.MY_BOOKINGS) {
            parameter("page", page)
            parameter("size", size)
        }.body()

    /** Cancels a booking. The answer (the updated booking) is not needed: lists are reloaded. */
    suspend fun cancelBooking(bookingId: String) {
        httpClient.post(ApiEndpoints.bookingCancel(bookingId))
    }

    suspend fun getLesson(lessonId: String): LessonResponseDto =
        httpClient.get(ApiEndpoints.lesson(lessonId)).body()

    suspend fun getZoomJoin(lessonId: String): ZoomJoinDto =
        httpClient.get(ApiEndpoints.lessonZoomJoin(lessonId)).body()

    suspend fun getLessonFiles(lessonId: String): List<LessonFileDto> =
        httpClient.get(ApiEndpoints.lessonFiles(lessonId)).body()

    suspend fun getTeacherExams(teacherProfileId: String): List<ExamSummaryDto> =
        httpClient.get(ApiEndpoints.teacherExams(teacherProfileId)).body()
}
