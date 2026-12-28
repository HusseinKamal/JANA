package com.hussein.jana.feature.home.topbar.data.repository

import com.hussein.jana.feature.home.tabs.live.data.mapper.liveCatching
import com.hussein.jana.feature.home.tabs.live.data.mapper.resolveUrl
import com.hussein.jana.feature.home.topbar.data.remote.StudentProfileApi
import com.hussein.jana.feature.home.topbar.domain.model.StudentIdentity
import com.hussein.jana.feature.home.topbar.domain.repository.StudentIdentityRepository

class StudentIdentityRepositoryImpl(
    private val api: StudentProfileApi,
) : StudentIdentityRepository {

    override suspend fun getIdentity(): Result<StudentIdentity> = liveCatching {
        val profile = api.getMyProfile()
        StudentIdentity(
            name = profile.fullName?.takeIf { it.isNotBlank() },
            // `avatarUrl` first; `profileImage` is the other photo field the backend exposes.
            avatarUrl = (profile.avatarUrl?.takeIf { it.isNotBlank() }
                ?: profile.profileImage?.takeIf { it.isNotBlank() })
                ?.let(::resolveUrl),
        )
    }
}