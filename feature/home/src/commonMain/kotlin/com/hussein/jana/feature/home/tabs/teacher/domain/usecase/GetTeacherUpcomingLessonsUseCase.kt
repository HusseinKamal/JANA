package com.hussein.jana.feature.home.tabs.teacher.domain.usecase

import com.hussein.jana.feature.home.tabs.live.domain.model.LessonStatus
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson
import com.hussein.jana.feature.home.tabs.live.domain.repository.LiveLessonRepository

/**
 * The active teacher's future lessons (first page of the student's lessons), de-duplicated,
 * with LIVE_NOW lessons first and the rest ordered by start time.
 */
class GetTeacherUpcomingLessonsUseCase(private val repository: LiveLessonRepository) {
    suspend operator fun invoke(): Result<List<LiveLesson>> {
        val upcoming = repository.getUpcomingLessonsSnapshot()
            .getOrElse { return Result.failure(it) }
        val (liveNow, rest) = upcoming
            .distinctBy { it.id }
            .partition { it.status == LessonStatus.LIVE_NOW }
        return Result.success(liveNow + rest.sortedBy { it.startEpochMs })
    }
}
