package com.freewhen.data.local

import com.freewhen.data.local.entity.CommentEntity
import com.freewhen.data.local.entity.DayNoteEntity
import com.freewhen.data.local.entity.NotificationEntity
import com.freewhen.data.local.entity.ProposalEntity
import com.freewhen.data.local.entity.SlotEntity
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.ProposalStatus
import com.freewhen.domain.calendar.model.SlotVisibility
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object CalendarSeedData {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    const val TODAY_BUSY_ID = "seed-slot-busy-today"
    const val TODAY_FREE_ID = "seed-slot-free-today"
    const val TODAY_PRIVATE_ID = "seed-slot-private-today"
    const val FUTURE_BUSY_ID = "seed-slot-busy-plus2"
    const val FUTURE_FREE_ID = "seed-slot-free-plus2"

    fun slots(): List<SlotEntity> {
        val today = LocalDate.now(zone)
        return listOf(
            slot(TODAY_BUSY_ID, today, 10, 0, 18, 0, EventOccupancy.BUSY, "Работа", null, SlotVisibility.FREE_BUSY),
            slot(TODAY_PRIVATE_ID, today, 15, 0, 16, 0, EventOccupancy.BUSY, "Врач", null, SlotVisibility.PRIVATE),
            slot(TODAY_FREE_ID, today, 19, 0, 21, 0, EventOccupancy.FREE, "Свободен", "можно центр", SlotVisibility.FRIENDS),
            slot(FUTURE_BUSY_ID, today.plusDays(2), 12, 0, 14, 0, EventOccupancy.BUSY, "Обед с клиентом", null, SlotVisibility.FREE_BUSY),
            slot(FUTURE_FREE_ID, today.plusDays(2), 18, 30, 20, 15, EventOccupancy.FREE, "Свободен", null, SlotVisibility.FRIENDS),
        )
    }

    fun notes(): List<DayNoteEntity> {
        val today = LocalDate.now(zone)
        return listOf(
            DayNoteEntity(
                dateIso = today.format(dateFormatter),
                note = "После работы можно центр",
            ),
        )
    }

    fun comments(): List<CommentEntity> {
        val today = LocalDate.now(zone)
        val now = Instant.now()
        return listOf(
            CommentEntity(
                id = "seed-comment-slot",
                targetType = CommentEntity.TARGET_SLOT,
                targetKey = TODAY_FREE_ID,
                authorName = "Иван",
                body = "давай в 19:30 у метро?",
                createdAtEpochMs = now.minusSeconds(3600).toEpochMilli(),
                isMine = false,
            ),
            CommentEntity(
                id = "seed-comment-day",
                targetType = CommentEntity.TARGET_DAY,
                targetKey = today.format(dateFormatter),
                authorName = "Анна",
                body = "ты сегодня в городе вечером?",
                createdAtEpochMs = now.minusSeconds(7200).toEpochMilli(),
                isMine = false,
            ),
        )
    }

    fun proposals(): List<ProposalEntity> {
        val now = Instant.now()
        return listOf(
            ProposalEntity(
                id = "seed-proposal-1",
                slotId = TODAY_FREE_ID,
                commentId = "seed-comment-slot",
                authorName = "Иван",
                body = "давай в 19:30 у метро?",
                status = ProposalStatus.PROPOSED.name,
                createdAtEpochMs = now.minusSeconds(3600).toEpochMilli(),
            ),
        )
    }

    fun notifications(): List<NotificationEntity> {
        val now = Instant.now()
        return listOf(
            NotificationEntity(
                id = "seed-notif-1",
                title = "Новое предложение",
                body = "Иван: давай в 19:30 у метро?",
                createdAtEpochMs = now.minusSeconds(3500).toEpochMilli(),
                isRead = false,
            ),
        )
    }

    private fun slot(
        id: String,
        day: LocalDate,
        startH: Int,
        startM: Int,
        endH: Int,
        endM: Int,
        occupancy: EventOccupancy,
        title: String,
        note: String?,
        visibility: SlotVisibility,
    ): SlotEntity =
        SlotEntity(
            id = id,
            startAtEpochMs = day.atTime(LocalTime.of(startH, startM)).atZone(zone).toInstant().toEpochMilli(),
            endAtEpochMs = day.atTime(LocalTime.of(endH, endM)).atZone(zone).toInstant().toEpochMilli(),
            occupancy = occupancy.name,
            title = title,
            note = note,
            visibility = visibility.name,
        )
}
