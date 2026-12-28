package com.hussein.jana.feature.auth.data.remote.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** OpenAPI `BrandingDto` returned by `GET /api/v1/branding/{teacherId}`. */
@Serializable
data class BrandingDto(
    val id: String,
    val teacherId: String,
    val teacherCode: String? = null,
    val displayName: String? = null,
    val tagline: String? = null,
    val logoUrl: String? = null,
    val bannerUrl: String? = null,
    val primaryColor: String? = null,
    val secondaryColor: String? = null,
    val aboutHtml: String? = null,
    val socialLinks: Map<String, JsonElement>? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
)
