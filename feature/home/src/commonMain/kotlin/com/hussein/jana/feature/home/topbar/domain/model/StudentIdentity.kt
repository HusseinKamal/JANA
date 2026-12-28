package com.hussein.jana.feature.home.topbar.domain.model

/** What the top bar shows for the student: the name (for initials) and the photo. */
data class StudentIdentity(
    val name: String?,
    /** Photo URL; relative paths are resolved against the server address by the repository. */
    val avatarUrl: String?,
)