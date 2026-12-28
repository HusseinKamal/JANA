package com.hussein.jana.feature.home.activeteacher.data.repository

import com.hussein.jana.core.session.SessionManager
import com.hussein.jana.feature.home.activeteacher.data.remote.ActiveTeacherApi
import com.hussein.jana.feature.home.activeteacher.data.remote.dto.EnrolledTeacherDto
import com.hussein.jana.feature.home.activeteacher.domain.model.ActiveTeacher
import com.hussein.jana.feature.home.activeteacher.domain.repository.ActiveTeacherRepository
import com.hussein.jana.feature.home.tabs.live.data.mapper.liveCatching
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveError
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Resolves the teacher of the active session from `GET /enrollment/teachers`.
 *
 * The session stores the teacher id/code used at login; it is matched case-insensitively against
 * `teacherProfileId` and `teacherCode`. If nothing matches and the student is enrolled with
 * exactly one teacher, that teacher is used. The result is cached per session account and
 * dropped when the account changes (logout, account switch).
 */
class ActiveTeacherRepositoryImpl(
    private val api: ActiveTeacherApi,
    private val sessionManager: SessionManager,
) : ActiveTeacherRepository {

    private val mutex = Mutex()
    private var cachedAccountId: String? = null
    private var cachedEnrollment: EnrolledTeacherDto? = null
    private var cachedSubject: String? = null

    override suspend fun getActiveTeacherProfileId(): Result<String> = liveCatching {
        mutex.withLock { resolveEnrollment().teacherProfileId }
    }

    override suspend fun getActiveTeacher(): Result<ActiveTeacher> = liveCatching {
        mutex.withLock {
            val enrollment = resolveEnrollment()
            val subject = cachedSubject
                ?: runCatching {
                    api.getTeacher(enrollment.teacherProfileId).subjects.firstOrNull()?.name.orEmpty()
                }.getOrNull()?.also { cachedSubject = it }
                ?: ""
            ActiveTeacher(
                profileId = enrollment.teacherProfileId,
                code = enrollment.teacherCode,
                displayName = enrollment.branding?.displayName?.takeIf { it.isNotBlank() }
                    ?: enrollment.fullName.orEmpty(),
                subject = subject,
            )
        }
    }

    /** Must be called with [mutex] held. */
    private suspend fun resolveEnrollment(): EnrolledTeacherDto {
        val session = sessionManager.activeSession.value ?: throw LiveError.Unauthorized
        if (cachedAccountId != session.accountId) {
            cachedAccountId = session.accountId
            cachedEnrollment = null
            cachedSubject = null
        }
        cachedEnrollment?.let { return it }
        val teachers = api.getEnrolledTeachers()
        val wanted = session.teacher.teacherId
        val match = teachers.firstOrNull {
            it.teacherProfileId.equals(wanted, ignoreCase = true) ||
                it.teacherCode.equals(wanted, ignoreCase = true)
        } ?: teachers.singleOrNull() ?: throw LiveError.NotFound
        cachedEnrollment = match
        return match
    }
}
