package com.hussein.jana.feature.home.tabs.live.domain.usecase

import com.hussein.jana.feature.home.tabs.live.domain.LessonChanges
import com.hussein.jana.feature.home.tabs.live.domain.repository.LiveLessonRepository

/** Cancels the student's booking on a lesson, then tells the lists to reload. */
class CancelBookingUseCase(
    private val repository: LiveLessonRepository,
) {
    suspend operator fun invoke(bookingId: String): Result<Unit> =
        repository.cancelBooking(bookingId).onSuccess { LessonChanges.notifyChanged() }
}
