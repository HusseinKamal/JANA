package com.hussein.jana.feature.home.activeteacher.domain.usecase

import com.hussein.jana.feature.home.activeteacher.domain.model.ActiveTeacher
import com.hussein.jana.feature.home.activeteacher.domain.repository.ActiveTeacherRepository

class GetActiveTeacherUseCase(
    private val repository: ActiveTeacherRepository,
) {
    suspend operator fun invoke(): Result<ActiveTeacher> = repository.getActiveTeacher()
}
