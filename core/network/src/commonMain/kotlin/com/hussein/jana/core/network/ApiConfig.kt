package com.hussein.jana.core.network

import com.hussein.jana.core.common.appBaseUrl

/**
 * Network configuration. [BASE_URL] comes from the per-platform `appBaseUrl`:
 *
 * - Android: `BuildConfig.BASE_URL`. Debug defaults to `http://10.0.2.2:8080` (emulator → host
 *   loopback). Override with `-Pjana.baseUrl=http://<host-ip>:8080`, or run
 *   `adb reverse tcp:8080 tcp:8080` and pass `-Pjana.baseUrl=http://localhost:8080` on a device.
 *   Cleartext HTTP is allowed only by the debug `network_security_config.xml`.
 * - Desktop (JVM): system property `-DBASE_URL=...`, default `http://localhost:8080`.
 * - iOS: `BASE_URL` key in `iosApp/Info.plist` (default `http://localhost:8080`; ATS allows
 *   local networking only).
 * - Production: `https://api.jana.app` (Android release build type; set the iOS plist value
 *   and desktop property accordingly for release builds).
 */
object ApiConfig {
    val BASE_URL get() = appBaseUrl

    /** API request/response logs are printed only when talking to a local http:// dev backend. */
    val isHttpLoggingEnabled: Boolean get() = BASE_URL.startsWith("http://")
    const val CONNECT_TIMEOUT_MS = 15_000L
    const val SOCKET_TIMEOUT_MS = 60_000L
    const val REQUEST_TIMEOUT_MS = 60_000L
}
