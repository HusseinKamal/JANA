package com.hussein.jana.feature.home.tabs.live.domain.usecase

import com.hussein.jana.feature.home.tabs.live.domain.model.ZoomJoinInfo
import com.hussein.jana.feature.home.tabs.live.domain.repository.LiveLessonRepository

class GetZoomJoinInfoUseCase(
    private val repository: LiveLessonRepository,
) {
    suspend operator fun invoke(lessonId: String): Result<ZoomJoinInfo> =
        repository.getZoomJoinInfo(lessonId)
}
