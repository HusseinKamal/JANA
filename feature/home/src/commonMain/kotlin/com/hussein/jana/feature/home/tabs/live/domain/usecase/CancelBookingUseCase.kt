package com.hussein.jana.feature.home.tabs.live.domain.usecase

import com.hussein.jana.feature.home.tabs.live.domain.repository.LiveLessonRepository

/** Cancels the student's booking on a lesson. */
class CancelBookingUseCase(
    private val repository: LiveLessonRepository,
) {
    suspend operator fun invoke(bookingId: String): Result<Unit> = repository.cancelBooking(bookingId)
}