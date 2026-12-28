package com.hussein.jana.feature.home.activeteacher.domain.repository

import com.hussein.jana.feature.home.activeteacher.domain.model.ActiveTeacher

interface ActiveTeacherRepository {
    /** Profile id of the active teacher; cached per session. */
    suspend fun getActiveTeacherProfileId(): Result<String>

    /** Active teacher with display name and subject; cached per session. */
    suspend fun getActiveTeacher(): Result<ActiveTeacher>
}
