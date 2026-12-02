package com.freewhen.data.local.mapper

import com.freewhen.data.local.entity.CommentEntity
import com.freewhen.data.local.entity.DayNoteEntity
import com.freewhen.data.local.entity.SlotEntity
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.SlotVisibility
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object CalendarLocalMapper {

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun toEntity(event: CalendarEvent, ownerId: String): SlotEntity =
        SlotEntity(
            id = event.id,
            ownerId = ownerId,
            startAtEpochMs = event.startAt.toEpochMilli(),
            endAtEpochMs = event.endAt.toEpochMilli(),
            occupancy = event.occupancy.name,
            title = event.title,
            note = event.note,
            visibility = event.visibility.name,
        )

    fun toDomain(entity: SlotEntity): CalendarEvent =
        CalendarEvent(
            id = entity.id,
            startAt = Instant.ofEpochMilli(entity.startAtEpochMs),
            endAt = Instant.ofEpochMilli(entity.endAtEpochMs),
            occupancy = EventOccupancy.valueOf(entity.occupancy),
            title = entity.title,
            note = entity.note,
            visibility = runCatching { SlotVisibility.valueOf(entity.visibility) }
                .getOrDefault(SlotVisibility.FRIENDS),
        )

    fun toEntity(
        ownerId: String,
        date: LocalDate,
        note: String,
    ): DayNoteEntity =
        DayNoteEntity(
            ownerId = ownerId,
            dateIso = date.format(dateFormatter),
            note = note,
        )

    fun dateIso(date: LocalDate): String = date.format(dateFormatter)

    fun parseDate(dateIso: String): LocalDate = LocalDate.parse(dateIso, dateFormatter)

    fun toEntity(comment: Comment): CommentEntity {
        val (type, key) = targetParts(comment.target)
        return CommentEntity(
            id = comment.id,
            targetType = type,
            targetKey = key,
            authorName = comment.authorName,
            body = comment.body,
            createdAtEpochMs = comment.createdAt.toEpochMilli(),
            isMine = comment.isMine,
        )
    }

    fun toDomain(entity: CommentEntity): Comment =
        Comment(
            id = entity.id,
            target = targetFrom(entity.targetType, entity.targetKey),
            authorName = entity.authorName,
            body = entity.body,
            createdAt = Instant.ofEpochMilli(entity.createdAtEpochMs),
            isMine = entity.isMine,
        )

    fun targetParts(target: CommentTarget): Pair<String, String> =
        when (target) {
            is CommentTarget.Day -> CommentEntity.TARGET_DAY to dateIso(target.date)
            is CommentTarget.Slot -> CommentEntity.TARGET_SLOT to target.slotId
        }

    private fun targetFrom(
        type: String,
        key: String,
    ): CommentTarget =
        when (type) {
            CommentEntity.TARGET_DAY -> CommentTarget.Day(parseDate(key))
            CommentEntity.TARGET_SLOT -> CommentTarget.Slot(key)
            else -> CommentTarget.Slot(key)
        }
}
