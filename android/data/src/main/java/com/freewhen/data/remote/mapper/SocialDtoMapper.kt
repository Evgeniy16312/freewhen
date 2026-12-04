package com.freewhen.data.remote.mapper

import com.freewhen.data.local.entity.CommentEntity
import com.freewhen.data.local.entity.MeetingParticipantEntity
import com.freewhen.data.local.entity.NotificationEntity
import com.freewhen.data.local.entity.ProposalEntity
import com.freewhen.data.local.mapper.CalendarLocalMapper
import com.freewhen.data.remote.api.CommentDto
import com.freewhen.data.remote.api.NotificationDto
import com.freewhen.data.remote.api.ParticipantDto
import com.freewhen.data.remote.api.ProposalDto
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.model.MeetingParticipant
import com.freewhen.domain.calendar.model.ProposalStatus
import com.freewhen.domain.calendar.model.SlotProposal
import java.time.Instant
import java.time.LocalDate

object SocialDtoMapper {

    fun commentToDomain(dto: CommentDto): Comment =
        Comment(
            id = dto.id,
            target = targetFrom(dto.targetType, dto.targetKey),
            authorName = dto.authorName,
            body = dto.body,
            createdAt = parseInstant(dto.createdAt),
            isMine = dto.isMine,
        )

    fun commentToEntity(dto: CommentDto): CommentEntity =
        CalendarLocalMapper.toEntity(commentToDomain(dto))

    fun proposalToDomain(dto: ProposalDto): SlotProposal =
        SlotProposal(
            id = dto.id,
            slotId = dto.eventId,
            commentId = dto.commentId,
            authorName = dto.authorName,
            body = dto.body,
            status = statusFrom(dto.status),
            createdAt = parseInstant(dto.createdAt),
        )

    fun proposalToEntity(dto: ProposalDto): ProposalEntity =
        ProposalEntity(
            id = dto.id,
            slotId = dto.eventId,
            commentId = dto.commentId,
            authorName = dto.authorName,
            body = dto.body,
            status = statusFrom(dto.status).name,
            createdAtEpochMs = parseInstant(dto.createdAt).toEpochMilli(),
        )

    fun participantToDomain(dto: ParticipantDto): MeetingParticipant =
        MeetingParticipant(
            id = dto.id,
            slotId = dto.eventId,
            displayName = dto.displayName,
            joinedAt = parseInstant(dto.joinedAt),
            isMe = dto.isMe,
        )

    fun participantToEntity(dto: ParticipantDto): MeetingParticipantEntity =
        MeetingParticipantEntity(
            id = dto.id,
            slotId = dto.eventId,
            displayName = dto.displayName,
            joinedAtEpochMs = parseInstant(dto.joinedAt).toEpochMilli(),
            isMe = dto.isMe,
        )

    fun notificationToEntity(dto: NotificationDto): NotificationEntity {
        val (title, body) = notificationCopy(dto)
        return NotificationEntity(
            id = dto.id,
            title = title,
            body = body,
            createdAtEpochMs = parseInstant(dto.createdAt).toEpochMilli(),
            isRead = dto.isRead,
        )
    }

    fun apiTargetType(target: CommentTarget): String =
        when (target) {
            is CommentTarget.Day -> "day"
            is CommentTarget.Slot -> "event"
        }

    fun apiTargetKey(target: CommentTarget): String =
        when (target) {
            is CommentTarget.Day -> CalendarLocalMapper.dateIso(target.date)
            is CommentTarget.Slot -> target.slotId
        }

    private fun notificationCopy(dto: NotificationDto): Pair<String, String> {
        val author = dto.payload["author_name"] ?: dto.payload["display_name"].orEmpty()
        val text = dto.payload["body"].orEmpty()
        return when (dto.type) {
            "proposal_created" -> "Новое предложение" to listOf(author, text).filter { it.isNotBlank() }.joinToString(": ")
            "proposal_confirmed" -> "Встреча подтверждена" to text.ifBlank { "Предложение принято" }
            "proposal_declined" -> "Предложение отклонено" to text.ifBlank { "Отклонено" }
            "comment_created" -> "Новый комментарий" to listOf(author, text).filter { it.isNotBlank() }.joinToString(": ")
            "meeting_joined" -> "Участник присоединился" to author.ifBlank { "Новый участник" }
            "common_window_invite" -> "Общее окно" to listOf(author, text).filter { it.isNotBlank() }.joinToString(": ")
            else -> "Уведомление" to text.ifBlank { author.ifBlank { "MyTime" } }
        }
    }

    private fun targetFrom(type: String, key: String): CommentTarget =
        when (type.lowercase()) {
            "day" -> CommentTarget.Day(LocalDate.parse(key))
            else -> CommentTarget.Slot(key)
        }

    private fun statusFrom(raw: String): ProposalStatus =
        when (raw.lowercase()) {
            "confirmed" -> ProposalStatus.CONFIRMED
            "declined" -> ProposalStatus.DECLINED
            else -> ProposalStatus.PROPOSED
        }

    private fun parseInstant(raw: String): Instant =
        runCatching { Instant.parse(raw) }
            .recoverCatching { Instant.parse(raw.replace(" ", "T")) }
            .getOrElse { Instant.now() }
}
