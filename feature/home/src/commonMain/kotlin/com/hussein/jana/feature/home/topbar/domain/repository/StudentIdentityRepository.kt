package com.hussein.jana.feature.home.topbar.domain.repository

import com.hussein.jana.feature.home.topbar.domain.model.StudentIdentity

interface StudentIdentityRepository {
    /** The student's name and photo from the backend (`GET /students/me`). */
    suspend fun getIdentity(): Result<StudentIdentity>
}