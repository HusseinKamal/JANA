package com.hussein.jana.feature.auth.data.session

import com.hussein.jana.core.session.SessionLogoutService
import com.hussein.jana.feature.auth.domain.usecase.LogoutUseCase

/** Lets other features (e.g. profile) log out without depending on feature:auth. */
class SessionLogoutServiceImpl(private val logoutUseCase: LogoutUseCase) : SessionLogoutService {
    override suspend fun logout() {
        logoutUseCase()
    }
}
