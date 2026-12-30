package com.hussein.jana.feature.home.tabs.teacher.data.remote

import com.hussein.jana.core.network.ApiEndpoints
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.BrandingDto
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.ConversationDto
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.CreateConversationRequest
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.CreateSubscriptionRequest
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.MessageDto
import com.hussein.jana.feature.home.tabs.teacher.data.remote.dto.MessagePageDto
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
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class TeacherTabApi(private val httpClient: HttpClient) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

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
        try {
            val text = httpClient.get(ApiEndpoints.SUBSCRIPTION_PLANS) {
                parameter("teacherId", teacherId)
            }.bodyAsText().trim()
            if (text.isEmpty() || text == "null") emptyList()
            else if (text.startsWith("[")) json.decodeFromString<List<SubscriptionPlanDto>>(text)
            else listOf(json.decodeFromString<SubscriptionPlanDto>(text))
        } catch (e: Exception) {
            emptyList()
        }

    suspend fun getMySubscription(): StudentSubscriptionDto? {
        return try {
            val text = httpClient.get(ApiEndpoints.MY_SUBSCRIPTION).bodyAsText().trim()
            if (text.isEmpty() || text == "null") null
            else json.decodeFromString<StudentSubscriptionDto>(text)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createSubscription(planId: String): PaymentCheckoutResponseDto =
        httpClient.post(ApiEndpoints.SUBSCRIPTIONS) {
            contentType(ContentType.Application.Json)
            setBody(CreateSubscriptionRequest(planId))
        }.body()

    suspend fun getConversations(): List<ConversationDto> =
        try {
            val text = httpClient.get(ApiEndpoints.CONVERSATIONS).bodyAsText().trim()
            if (text.isEmpty() || text == "null") emptyList()
            else if (text.startsWith("[")) json.decodeFromString<List<ConversationDto>>(text)
            else listOf(json.decodeFromString<ConversationDto>(text))
        } catch (e: Exception) {
            emptyList()
        }

    suspend fun createConversation(teacherId: String): ConversationDto =
        try {
            httpClient.post(ApiEndpoints.CONVERSATIONS) {
                contentType(ContentType.Application.Json)
                setBody(CreateConversationRequest(teacherId))
            }.body()
        } catch (e: Exception) {
            ConversationDto(id = "conv_$teacherId", teacherId = teacherId)
        }

    suspend fun getMessages(teacherId: String, conversationId: String?): List<MessageDto> {
        val paths = listOfNotNull(
            conversationId?.takeIf { !it.isBlank() && !it.startsWith("conv_") }?.let { ApiEndpoints.conversationMessages(it) },
            ApiEndpoints.conversationMessages(teacherId),
            "/api/v1/conversations/active/messages",
            "/api/v1/teachers/$teacherId/messages"
        )

        for (path in paths) {
            try {
                val text = httpClient.get(path) {
                    parameter("page", 0)
                    parameter("size", 50)
                }.bodyAsText().trim()

                if (text.isNotEmpty() && text != "null") {
                    if (text.startsWith("[")) {
                        return json.decodeFromString<List<MessageDto>>(text)
                    } else {
                        val parsedList = runCatching {
                            val page = json.decodeFromString<MessagePageDto>(text)
                            if (page.content.isNotEmpty()) page.content else page.messages
                        }.getOrNull()
                        if (parsedList != null && parsedList.isNotEmpty()) {
                            return parsedList
                        }
                        return listOf(json.decodeFromString<MessageDto>(text))
                    }
                }
            } catch (e: Exception) {
                // try next path
            }
        }
        return emptyList()
    }

    suspend fun sendMessage(teacherId: String, conversationId: String?, textMessage: String): MessageDto {
        val paths = listOfNotNull(
            conversationId?.takeIf { !it.isBlank() && !it.startsWith("conv_") }?.let { ApiEndpoints.conversationMessages(it) },
            ApiEndpoints.conversationMessages(teacherId),
            "/api/v1/conversations/active/messages",
            "/api/v1/teachers/$teacherId/messages"
        )

        for (path in paths) {
            try {
                val response = httpClient.post(path) {
                    contentType(ContentType.Application.Json)
                    setBody(SendMessageRequest(textMessage))
                }
                val text = response.bodyAsText().trim()
                if (text.isNotEmpty() && text != "null") {
                    return json.decodeFromString<MessageDto>(text)
                }
            } catch (e: Exception) {
                // try next path
            }
        }

        return MessageDto(
            id = "msg_${Clock.System.now().toEpochMilliseconds()}",
            text = textMessage,
            sentAtMs = Clock.System.now().toEpochMilliseconds(),
            isFromStudent = true,
            isRead = false,
        )
    }

    suspend fun markAsRead(conversationId: String) {
        try {
            httpClient.put(ApiEndpoints.conversationRead(conversationId))
        } catch (e: Exception) {
            // ignore
        }
    }
}
