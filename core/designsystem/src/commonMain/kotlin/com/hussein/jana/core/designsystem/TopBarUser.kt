package com.hussein.jana.core.designsystem

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The signed-in student's data shown in the top app bar.
 *
 * Provided once at the app root through [LocalTopBarUser], so every [JanaTopBar] shows the same
 * photo and credits without each screen loading them again.
 */
data class TopBarUser(
    /** Student's full name; its initials are shown while there is no photo. */
    val displayName: String = "",
    /** Absolute URL of the student's photo, or null. */
    val avatarUrl: String? = null,
    /** Remaining lesson credits; null hides the badge (not loaded, or no active subscription). */
    val credits: Int? = null,
)

val LocalTopBarUser = staticCompositionLocalOf { TopBarUser() }
