package com.hussein.jana.feature.home.credits.domain.usecase

import com.hussein.jana.feature.home.credits.domain.model.StudentCredits
import com.hussein.jana.feature.home.credits.domain.repository.CreditsRepository

class GetStudentCreditsUseCase(
    private val repository: CreditsRepository,
) {
    suspend operator fun invoke(): Result<StudentCredits?> = repository.getCredits()
}
