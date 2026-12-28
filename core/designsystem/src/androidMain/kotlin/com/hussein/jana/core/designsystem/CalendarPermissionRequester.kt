package com.hussein.jana.core.designsystem

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Bridges the calendar runtime-permission prompt to suspend code. The Activity calls [attach]
 * in `onCreate` (before it is started); every new Activity instance replaces the launcher, so
 * configuration changes are safe.
 */
object CalendarPermissionRequester {
    private val permissions = arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
    private var launcher: ActivityResultLauncher<Array<String>>? = null
    private var pending: CompletableDeferred<Boolean>? = null
    private val mutex = Mutex()

    fun attach(activity: ComponentActivity) {
        launcher = activity.registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { result ->
            pending?.complete(permissions.all { result[it] == true })
        }
    }

    /** True when both calendar permissions are granted, asking the user first if needed. */
    suspend fun ensureCalendarPermission(): Boolean {
        if (isGranted()) return true
        val launcher = launcher ?: return false
        return mutex.withLock {
            if (isGranted()) return@withLock true
            val deferred = CompletableDeferred<Boolean>()
            pending = deferred
            try {
                launcher.launch(permissions)
                deferred.await()
            } finally {
                pending = null
            }
        }
    }

    private fun isGranted(): Boolean {
        val ctx = _appContext ?: return false
        return permissions.all {
            ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED
        }
    }
}
