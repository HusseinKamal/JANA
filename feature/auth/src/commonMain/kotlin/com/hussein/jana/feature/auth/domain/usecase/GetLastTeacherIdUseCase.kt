package com.hussein.jana.feature.auth.domain.usecase

import com.hussein.jana.feature.auth.domain.repository.AuthRepository

class GetLastTeacherIdUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(): String? = repository.lastTeacherId()
}
