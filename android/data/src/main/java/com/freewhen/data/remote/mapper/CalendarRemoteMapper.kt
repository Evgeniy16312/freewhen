package com.freewhen.data.remote.mapper

import com.freewhen.data.local.entity.CommentEntity
import com.freewhen.data.remote.dto.CommentDto
import com.freewhen.data.remote.dto.CreateCommentRequestDto
import com.freewhen.data.remote.dto.CreateSlotRequestDto
import com.freewhen.data.remote.dto.SlotDto
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.SlotVisibility
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object CalendarRemoteMapper {

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun toDomain(dto: SlotDto): CalendarEvent =
        CalendarEvent(
            id = dto.id,
            startAt = Instant.parse(dto.startAt),
            endAt = Instant.parse(dto.endAt),
            occupancy = EventOccupancy.valueOf(dto.occupancy.uppercase()),
            title = dto.title,
            note = dto.note,
            visibility = runCatching { SlotVisibility.valueOf(dto.visibility.uppercase()) }
                .getOrDefault(SlotVisibility.FRIENDS),
        )

    fun toCreateRequest(event: CalendarEvent): CreateSlotRequestDto =
        CreateSlotRequestDto(
            startAt = event.startAt.toString(),
            endAt = event.endAt.toString(),
            occupancy = event.occupancy.name,
            title = event.title,
            note = event.note,
            visibility = event.visibility.name,
        )

    fun toDomain(dto: CommentDto): Comment =
        Comment(
            id = dto.id,
            target = when (dto.targetType.uppercase()) {
                CommentEntity.TARGET_DAY -> CommentTarget.Day(LocalDate.parse(dto.targetKey, dateFormatter))
                else -> CommentTarget.Slot(dto.targetKey)
            },
            authorName = dto.authorName,
            body = dto.body,
            createdAt = Instant.parse(dto.createdAt),
            isMine = dto.isMine,
        )

    fun toCreateRequest(
        target: CommentTarget,
        body: String,
    ): CreateCommentRequestDto {
        val (type, key) = when (target) {
            is CommentTarget.Day -> CommentEntity.TARGET_DAY to target.date.format(dateFormatter)
            is CommentTarget.Slot -> CommentEntity.TARGET_SLOT to target.slotId
        }
        return CreateCommentRequestDto(
            targetType = type,
            targetKey = key,
            body = body,
        )
    }
}
