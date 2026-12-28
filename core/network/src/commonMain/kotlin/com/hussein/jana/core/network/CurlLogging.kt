package com.hussein.jana.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.plugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import io.ktor.http.encodedPath
import io.ktor.http.content.TextContent

/**
 * Prints a complete, copy-pasteable `curl` command for every API call, next to the request and
 * response logs from Ktor's `Logging` plugin. Filter Logcat by tag `JanaHttp`.
 *
 * The command contains the real request body and bearer token so it can be replayed in a
 * terminal. Only install it for local/dev backends (see [ApiConfig.isHttpLoggingEnabled]).
 */
internal fun HttpClient.installCurlLogging(tokenStore: BearerTokenStore) {
    plugin(HttpSend).intercept { request ->
        platformLog(CURL_TAG, request.toCurl(tokenStore))
        execute(request)
    }
}

private const val CURL_TAG = "JanaHttp"

private suspend fun HttpRequestBuilder.toCurl(tokenStore: BearerTokenStore): String {
    val fullUrl = url.buildString()
    val parts = mutableListOf("curl -s -X ${method.value} ${fullUrl.shellQuote()}")

    val sent = mutableMapOf<String, String>()
    headers.entries().forEach { (name, values) -> sent[name] = values.joinToString(", ") }

    val content = body as? OutgoingContent
    content?.contentType?.let { sent.getOrPut(HttpHeaders.ContentType) { it.toString() } }

    // The Auth plugin adds the bearer token later in the pipeline; mirror its rule here.
    if (!AuthEndpoints.isPublicPath(url.encodedPath)) {
        tokenStore.accessToken()?.let { sent.getOrPut(HttpHeaders.Authorization) { "Bearer $it" } }
    }

    sent.forEach { (name, value) -> parts += "-H ${"$name: $value".shellQuote()}" }

    val text = when (content) {
        is TextContent -> content.text
        is OutgoingContent.ByteArrayContent -> content.bytes().decodeToString()
        else -> null
    }
    if (!text.isNullOrEmpty()) parts += "-d ${text.shellQuote()}"

    return parts.joinToString(" \\\n  ")
}

/** Single-quotes [this] for a POSIX shell, escaping embedded single quotes. */
private fun String.shellQuote(): String = "'" + replace("'", "'\\''") + "'"
