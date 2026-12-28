package com.hussein.jana.feature.home.credits.data.remote

import com.hussein.jana.core.network.ApiEndpoints
import com.hussein.jana.feature.home.credits.data.remote.dto.SubscriptionDto
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json

/** Throws Ktor exceptions on non-2xx (the client uses expectSuccess = true). */
class CreditsApi(private val httpClient: HttpClient) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /**
     * The active subscription, or `null` for a student without one: the backend answers
     * `200` with an empty body then, which the JSON converter cannot decode on its own.
     */
    suspend fun getMySubscription(): SubscriptionDto? {
        val text = httpClient.get(ApiEndpoints.MY_SUBSCRIPTION).bodyAsText().trim()
        if (text.isEmpty() || text == "null") return null
        return json.decodeFromString(SubscriptionDto.serializer(), text)
    }
}
