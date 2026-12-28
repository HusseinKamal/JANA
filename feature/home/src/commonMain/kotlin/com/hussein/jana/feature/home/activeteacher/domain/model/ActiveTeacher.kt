package com.hussein.jana.feature.home.activeteacher.domain.model

/** The teacher whose platform the student is logged in to. */
data class ActiveTeacher(
    /** Teacher profile UUID, the id used by `/teachers/{id}` and `/teachers/{id}/exams`. */
    val profileId: String,
    val code: String,
    /** Branding display name when set, else the teacher's full name. */
    val displayName: String,
    /** First subject the teacher teaches; empty when the teacher has none. */
    val subject: String,
)
