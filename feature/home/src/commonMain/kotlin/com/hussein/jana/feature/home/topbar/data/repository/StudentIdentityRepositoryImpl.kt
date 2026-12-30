package com.hussein.jana.feature.home.topbar.data.repository

import com.hussein.jana.core.network.JwtExpiry
import com.hussein.jana.core.session.SessionManager
import com.hussein.jana.feature.home.tabs.live.data.mapper.resolveUrl
import com.hussein.jana.feature.home.topbar.data.remote.StudentProfileApi
import com.hussein.jana.feature.home.topbar.domain.model.StudentIdentity
import com.hussein.jana.feature.home.topbar.domain.repository.StudentIdentityRepository

class StudentIdentityRepositoryImpl(
    private val api: StudentProfileApi,
    private val sessionManager: SessionManager,
) : StudentIdentityRepository {

    override suspend fun getIdentity(): Result<StudentIdentity> = runCatching {
        val profile = runCatching { api.getMyProfile() }.getOrNull()
        val token = sessionManager.activeSession.value?.accessToken
        val jwtName = token?.let { JwtExpiry.extractClaim(it, "fullName") ?: JwtExpiry.extractClaim(it, "name") }
        val jwtAvatar = token?.let { JwtExpiry.extractClaim(it, "avatarUrl") ?: JwtExpiry.extractClaim(it, "profileImage") }

        val name = profile?.fullName?.takeIf { !it.isBlank() }
            ?: jwtName?.takeIf { !it.isBlank() }
            ?: sessionManager.activeSession.value?.user?.fullName

        val avatar = profile?.avatarUrl?.takeIf { !it.isBlank() }
            ?: profile?.profileImage?.takeIf { !it.isBlank() }
            ?: jwtAvatar?.takeIf { !it.isBlank() }
            ?: sessionManager.activeSession.value?.user?.avatarUrl

        StudentIdentity(
            name = name?.takeIf { !it.isBlank() },
            avatarUrl = avatar?.takeIf { !it.isBlank() }?.let(::resolveUrl),
        )
    }
}
