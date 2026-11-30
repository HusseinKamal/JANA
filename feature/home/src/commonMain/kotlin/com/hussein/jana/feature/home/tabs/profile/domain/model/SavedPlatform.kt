package com.hussein.jana.feature.home.tabs.profile.domain.model

import com.hussein.jana.feature.home.TeacherGender

data class SavedPlatform(
    val code: String,
    val teacherName: String,
    val teacherGender: TeacherGender = TeacherGender.MALE,
    val subject: String,
    val isActive: Boolean = false,
)
