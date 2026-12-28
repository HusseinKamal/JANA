package com.hussein.jana.feature.home.tabs.live.domain.usecase

import androidx.paging.PagingData
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson
import com.hussein.jana.feature.home.tabs.live.domain.repository.LiveLessonRepository
import kotlinx.coroutines.flow.Flow

class GetPreviousLiveLessonsUseCase(
    private val repository: LiveLessonRepository,
) {
    operator fun invoke(): Flow<PagingData<LiveLesson>> = repository.previousLessons()
}
