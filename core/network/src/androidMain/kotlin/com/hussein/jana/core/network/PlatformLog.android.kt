package com.hussein.jana.core.network

import android.util.Log

internal actual fun platformLog(tag: String, message: String) {
    Log.d(tag, message)
}
