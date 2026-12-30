package com.hussein.jana.core.network

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Reads claims and expiration of a JWT access token.
 */
object JwtExpiry {

    /** `exp` in seconds since the epoch, or null when [jwt] is not a readable JWT. */
    @OptIn(ExperimentalEncodingApi::class)
    fun expiresAtSeconds(jwt: String): Long? = runCatching {
        val payload = jwt.split('.').getOrNull(1) ?: return null
        val json = Base64.UrlSafe
            .withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)
            .decode(payload)
            .decodeToString()
        Json.parseToJsonElement(json).jsonObject["exp"]?.jsonPrimitive?.longOrNull
    }.getOrNull()

    @OptIn(ExperimentalEncodingApi::class)
    fun extractClaim(jwt: String, claimKey: String): String? = runCatching {
        val payload = jwt.split('.').getOrNull(1) ?: return null
        val json = Base64.UrlSafe
            .withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)
            .decode(payload)
            .decodeToString()
        Json.parseToJsonElement(json).jsonObject[claimKey]?.jsonPrimitive?.content
    }.getOrNull()

    /**
     * True when the token has expired or will within [leewaySeconds]. An unreadable token is
     * treated as still valid so the normal refresh-on-401 path decides.
     */
    fun isExpiring(jwt: String, nowMs: Long, leewaySeconds: Long): Boolean {
        val exp = expiresAtSeconds(jwt) ?: return false
        return nowMs / 1000 + leewaySeconds >= exp
    }
}
