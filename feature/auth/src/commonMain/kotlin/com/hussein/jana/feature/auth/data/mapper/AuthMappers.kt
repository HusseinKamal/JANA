package com.hussein.jana.feature.auth.data.mapper

import com.hussein.jana.core.session.model.SessionAccount
import com.hussein.jana.core.session.model.SessionTeacher
import com.hussein.jana.core.session.model.SessionUser
import com.hussein.jana.core.session.model.accountIdOf
import com.hussein.jana.feature.auth.data.remote.dto.AuthResponseDto
import com.hussein.jana.feature.auth.data.remote.dto.BrandingDto
import com.hussein.jana.feature.auth.data.remote.dto.UserSummaryDto
import com.hussein.jana.feature.auth.domain.model.AuthSession
import com.hussein.jana.feature.auth.domain.model.AuthUser
import com.hussein.jana.feature.auth.domain.model.TeacherBranding

fun BrandingDto.toDomain(): TeacherBranding = TeacherBranding(
    id = id,
    teacherId = teacherId,
    displayName = displayName,
    tagline = tagline,
    logoUrl = logoUrl,
    bannerUrl = bannerUrl,
    primaryColor = primaryColor,
    secondaryColor = secondaryColor,
    teacherCode = teacherCode,
)

fun UserSummaryDto.toDomain(): AuthUser = AuthUser(
    id = id,
    email = email,
    fullName = fullName,
    avatarUrl = avatarUrl,
    role = role,
    status = status,
    emailVerified = emailVerified,
    profileComplete = profileComplete,
)

fun AuthResponseDto.toAuthSession(teacher: TeacherBranding): AuthSession = AuthSession(
    teacher = teacher,
    user = user.toDomain(),
    isNewUser = isNewUser,
)

/** Persisted, encrypted session record for this student on this teacher's platform. */
fun AuthResponseDto.toSessionAccount(teacher: TeacherBranding): SessionAccount = SessionAccount(
    accountId = accountIdOf(teacher.teacherId, user.id),
    teacher = SessionTeacher(
        teacherId = teacher.teacherId,
        displayName = teacher.displayName,
        logoUrl = teacher.logoUrl,
        primaryColor = teacher.primaryColor,
        secondaryColor = teacher.secondaryColor,
    ),
    user = SessionUser(
        id = user.id,
        email = user.email,
        fullName = user.fullName,
        avatarUrl = user.avatarUrl,
        emailVerified = user.emailVerified,
        profileComplete = user.profileComplete,
    ),
    accessToken = accessToken,
    refreshToken = refreshToken,
)
