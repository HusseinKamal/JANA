@file:OptIn(ExperimentalTime::class)

package com.hussein.jana.feature.home.tabs.teacher.data.repository

import com.hussein.jana.feature.home.activeteacher.domain.repository.ActiveTeacherRepository
import com.hussein.jana.feature.home.tabs.teacher.data.remote.TeacherTabApi
import com.hussein.jana.feature.home.tabs.teacher.domain.model.ChatMessage
import com.hussein.jana.feature.home.tabs.teacher.domain.repository.TeacherChatRepository
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

class TeacherChatRepositoryImpl(
    private val api: TeacherTabApi,
    private val activeTeacherRepository: ActiveTeacherRepository,
) : TeacherChatRepository {

    override suspend fun getMessages(): Result<List<ChatMessage>> = runCatching {
        val teacherId = activeTeacherRepository.getActiveTeacherProfileId().getOrThrow()
        val conversations = runCatching { api.getConversations() }.getOrDefault(emptyList())
        val conversationId = conversations.firstOrNull { it.teacherId == teacherId }?.id

        val dtos = api.getMessages(teacherId, conversationId)
        dtos.map { dto ->
            val timestampStr = dto.createdAt ?: dto.sentAt
            val sentAtMs = dto.sentAtMs ?: timestampStr?.let {
                runCatching { Instant.parse(it).toEpochMilliseconds() }.getOrNull()
            } ?: nowMs()

            val isFromStudent = dto.isFromStudent ?: (dto.senderRole?.uppercase() == "STUDENT")

            ChatMessage(
                id = dto.id,
                text = dto.effectiveText,
                sentAtMs = sentAtMs,
                isFromStudent = isFromStudent,
                isRead = dto.isRead,
            )
        }
    }

    override suspend fun sendMessage(text: String): Result<ChatMessage> = runCatching {
        val teacherId = activeTeacherRepository.getActiveTeacherProfileId().getOrThrow()
        val conversations = runCatching { api.getConversations() }.getOrDefault(emptyList())
        val conversationId = conversations.firstOrNull { it.teacherId == teacherId }?.id

        val dto = api.sendMessage(teacherId, conversationId, text)
        val timestampStr = dto.createdAt ?: dto.sentAt
        val sentAtMs = dto.sentAtMs ?: timestampStr?.let {
            runCatching { Instant.parse(it).toEpochMilliseconds() }.getOrNull()
        } ?: nowMs()

        val isFromStudent = dto.isFromStudent ?: (dto.senderRole?.uppercase() == "STUDENT")

        ChatMessage(
            id = dto.id,
            text = dto.effectiveText,
            sentAtMs = sentAtMs,
            isFromStudent = isFromStudent,
            isRead = dto.isRead,
        )
    }

    private fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()
}
