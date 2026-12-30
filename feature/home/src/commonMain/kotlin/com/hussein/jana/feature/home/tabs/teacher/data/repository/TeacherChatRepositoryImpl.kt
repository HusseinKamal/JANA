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

    private suspend fun getOrCreateConversationId(): String {
        val teacherId = activeTeacherRepository.getActiveTeacherProfileId().getOrThrow()
        val conversations = api.getConversations()
        val existing = conversations.firstOrNull { it.teacherId == teacherId }
        if (existing != null) return existing.id
        val created = api.createConversation(teacherId)
        return created.id
    }

    override suspend fun getMessages(): Result<List<ChatMessage>> = runCatching {
        val conversationId = getOrCreateConversationId()
        val dtos = api.getMessages(conversationId)
        dtos.map { dto ->
            val sentAtMs = dto.sentAtMs ?: dto.sentAt?.let {
                runCatching { Instant.parse(it).toEpochMilliseconds() }.getOrNull()
            } ?: nowMs()

            val isFromStudent = dto.isFromStudent ?: (dto.senderRole?.uppercase() == "STUDENT")

            ChatMessage(
                id = dto.id,
                text = dto.text,
                sentAtMs = sentAtMs,
                isFromStudent = isFromStudent,
                isRead = dto.isRead,
            )
        }
    }

    override suspend fun sendMessage(text: String): Result<ChatMessage> = runCatching {
        val conversationId = getOrCreateConversationId()
        val dto = api.sendMessage(conversationId, text)
        val sentAtMs = dto.sentAtMs ?: dto.sentAt?.let {
            runCatching { Instant.parse(it).toEpochMilliseconds() }.getOrNull()
        } ?: nowMs()

        val isFromStudent = dto.isFromStudent ?: (dto.senderRole?.uppercase() == "STUDENT")

        ChatMessage(
            id = dto.id,
            text = dto.text,
            sentAtMs = sentAtMs,
            isFromStudent = isFromStudent,
            isRead = dto.isRead,
        )
    }

    private fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()
}
