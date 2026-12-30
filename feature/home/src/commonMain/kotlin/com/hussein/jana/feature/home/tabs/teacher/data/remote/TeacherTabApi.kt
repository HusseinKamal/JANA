package com.hussein.jana.feature.home.tabs.teacher.data.remote

import com.hussein.jana.core.network.ApiEndpoints
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.BrandingDto
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.ConversationDto
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.CreateConversationRequest
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.CreateSubscriptionRequest
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.MessageDto
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.PaymentCheckoutResponseDto
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.SendMessageRequest
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.StudentSubscriptionDto
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.SubscriptionPlanDto
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.TeacherCoursePageDto
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.TeacherProfileDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody

class TeacherTabApi(private val httpClient: HttpClient) {

    suspend fun getTeacherProfile(teacherProfileId: String): TeacherProfileDto =
        httpClient.get(ApiEndpoints.teacher(teacherProfileId)).body()

    suspend fun getBranding(teacherId: String): BrandingDto =
        httpClient.get("/api/v1/branding/$teacherId").body()

    suspend fun getTeacherCourses(teacherId: String, page: Int, size: Int): TeacherCoursePageDto =
        httpClient.get(ApiEndpoints.teacherCourses(teacherId)) {
            parameter("page", page)
            parameter("size", size)
        }.body()

    suspend fun getSubscriptionPlans(teacherId: String): List<SubscriptionPlanDto> =
        httpClient.get(ApiEndpoints.SUBSCRIPTION_PLANS) {
            parameter("teacherId", teacherId)
        }.body()

    suspend fun getMySubscription(): StudentSubscriptionDto? {
        return try {
            httpClient.get(ApiEndpoints.MY_SUBSCRIPTION).body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createSubscription(planId: String): PaymentCheckoutResponseDto =
        httpClient.post(ApiEndpoints.SUBSCRIPTIONS) {
            setBody(CreateSubscriptionRequest(planId))
        }.body()

    suspend fun getConversations(): List<ConversationDto> =
        httpClient.get(ApiEndpoints.CONVERSATIONS).body()

    suspend fun createConversation(teacherId: String): ConversationDto =
        httpClient.post(ApiEndpoints.CONVERSATIONS) {
            setBody(CreateConversationRequest(teacherId))
        }.body()

    suspend fun getMessages(conversationId: String): List<MessageDto> =
        httpClient.get(ApiEndpoints.conversationMessages(conversationId)).body()

    suspend fun sendMessage(conversationId: String, text: String): MessageDto =
        httpClient.post(ApiEndpoints.conversationMessages(conversationId)) {
            setBody(SendMessageRequest(text))
        }.body()

    suspend fun markAsRead(conversationId: String) {
        httpClient.put(ApiEndpoints.conversationRead(conversationId))
    }
}
