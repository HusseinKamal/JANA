package com.hussein.jana.feature.home.topbar.domain.usecase

import com.hussein.jana.feature.home.topbar.domain.model.StudentIdentity
import com.hussein.jana.feature.home.topbar.domain.repository.StudentIdentityRepository

class GetStudentIdentityUseCase(
    private val repository: StudentIdentityRepository,
) {
    suspend operator fun invoke(): Result<StudentIdentity> = repository.getIdentity()
}