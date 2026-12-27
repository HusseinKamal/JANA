package com.hussein.jana.core.network

import io.ktor.client.plugins.logging.Logger

/**
 * Prints every API request and response (Ktor `Logging`, level ALL) to the console.
 *
 * - Android: Logcat, filter by tag `JanaHttp`.
 * - Desktop / iOS: standard output.
 *
 * Passwords in JSON bodies are masked. The `Authorization` header is masked by the plugin.
 * Long bodies are split into chunks because Logcat drops lines longer than ~4000 chars.
 */
object JanaHttpLogger : Logger {
    private const val TAG = "JanaHttp"
    private const val CHUNK = 3_500
    private val passwordField = Regex("""("(?:password|newPassword|confirmPassword)"\s*:\s*)"[^"]*"""")

    override fun log(message: String) {
        val safe = message.replace(passwordField, "$1\"***\"")
        safe.chunked(CHUNK).forEach { platformLog(TAG, it) }
    }
}

/** Platform console output: android.util.Log on Android, println elsewhere. */
internal expect fun platformLog(tag: String, message: String)
