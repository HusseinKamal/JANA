package com.hussein.jana.feature.home.tabs.teacher.data.repository

import com.hussein.jana.feature.home.TeacherGender
import com.hussein.jana.feature.home.activeteacher.domain.repository.ActiveTeacherRepository
import com.hussein.jana.feature.home.tabs.teacher.data.remote.TeacherTabApi
import com.hussein.jana.feature.home.tabs.teacher.domain.model.TeacherProfile
import com.hussein.jana.feature.home.tabs.teacher.domain.repository.TeacherProfileRepository

class TeacherProfileRepositoryImpl(
    private val api: TeacherTabApi,
    private val activeTeacherRepository: ActiveTeacherRepository,
) : TeacherProfileRepository {

    override suspend fun getActiveTeacherProfile(): Result<TeacherProfile> = runCatching {
        val teacherProfileId = activeTeacherRepository.getActiveTeacherProfileId().getOrThrow()
        val dto = api.getTeacherProfile(teacherProfileId)
        val branding = runCatching { api.getBranding(teacherProfileId) }.getOrNull()

        val name = branding?.displayName?.takeIf { !it.isBlank() }
            ?: dto.fullName
            ?: dto.teacherCode.takeIf { !it.isBlank() }
            ?: "Teacher"

        val subject = dto.subjects.firstOrNull()?.name ?: "General"
        val bio = dto.bio ?: branding?.tagline ?: dto.qualifications ?: ""
        val photoUrl = dto.profileImage ?: branding?.logoUrl

        TeacherProfile(
            id = dto.id,
            name = name,
            gender = TeacherGender.MALE,
            subject = subject,
            bio = bio,
            photoUrl = photoUrl,
            qualifications = dto.qualifications,
            experienceYears = dto.experienceYears,
            averageRating = dto.averageRating,
            reviewCount = dto.reviewCount,
            bannerUrl = branding?.bannerUrl,
            tagline = branding?.tagline,
        )
    }
}
