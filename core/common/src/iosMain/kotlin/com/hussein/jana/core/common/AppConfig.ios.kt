package com.hussein.jana.core.common

import platform.Foundation.NSBundle

/**
 * Reads BASE_URL from Info.plist at runtime so staging/debug builds can point
 * to a different server without a code change. Falls back to the local dev
 * backend when the key is absent, matching the Info.plist default.
 */
actual val appBaseUrl: String
    get() = NSBundle.mainBundle.infoDictionary?.get("BASE_URL") as? String
        ?: "http://localhost:8080"
