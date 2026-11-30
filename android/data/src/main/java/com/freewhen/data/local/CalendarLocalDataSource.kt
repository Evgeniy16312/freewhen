package com.freewhen.data.local

import com.freewhen.data.local.dao.CalendarDao
import com.freewhen.data.local.entity.CommentEntity
import com.freewhen.data.local.entity.DayNoteEntity
import com.freewhen.data.local.mapper.CalendarLocalMapper
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.model.DayMarker
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.calendar.model.SlotVisibility
import com.freewhen.domain.calendar.model.VisibilityPolicy
import com.freewhen.domain.calendar.repository.DaySnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalendarLocalDataSource @Inject constructor(
    private val dao: CalendarDao,
) {
    private val zone = ZoneId.systemDefault()
    private val seedMutex = Mutex()
    private var seeded = false

    suspend fun ensureSeeded() {
        if (seeded) return
        seedMutex.withLock {
            if (seeded) return
            if (dao.slotCount() == 0) {
                dao.upsertSlots(CalendarSeedData.slots())
                dao.upsertComments(CalendarSeedData.comments())
                CalendarSeedData.notes().forEach { dao.upsertNote(it) }
            }
            seeded = true
        }
    }

    fun observeSlotsBetween(
        from: Instant,
        to: Instant,
    ): Flow<List<CalendarEvent>> =
        dao.observeSlotsBetween(from.toEpochMilli(), to.toEpochMilli())
            .map { list -> list.map(CalendarLocalMapper::toDomain) }

    fun observeNote(day: LocalDate): Flow<String> =
        dao.observeNote(CalendarLocalMapper.dateIso(day)).map { it?.note.orEmpty() }

    fun observeAllComments(): Flow<List<Comment>> =
        dao.observeAllComments().map { list -> list.map(CalendarLocalMapper::toDomain) }

    fun observeComments(target: CommentTarget): Flow<List<Comment>> {
        val (type, key) = CalendarLocalMapper.targetParts(target)
        return dao.observeComments(type, key).map { list -> list.map(CalendarLocalMapper::toDomain) }
    }

    fun observeMonthMarkers(
        month: YearMonth,
        asViewer: Boolean,
        grant: FriendGrant,
    ): Flow<List<DayMarker>> {
        val from = month.atDay(1).atStartOfDay(zone).toInstant()
        val to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant()
        return combine(
            observeSlotsBetween(from, to),
            observeAllComments(),
        ) { events, comments ->
            val projected = events.mapNotNull { event ->
                VisibilityPolicy.projectSlot(event, asViewer = asViewer, grant = grant)?.event
            }
            markersForMonth(month, projected, comments, asViewer, grant)
        }
    }

    fun observeDaySnapshot(
        day: LocalDate,
        asViewer: Boolean,
        grant: FriendGrant,
    ): Flow<DaySnapshot> {
        val dayStart = day.atStartOfDay(zone).toInstant()
        val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant()
        return combine(
            observeSlotsBetween(dayStart, dayEnd),
            observeNote(day),
            observeAllComments(),
        ) { events, note, comments ->
            val projected = events.mapNotNull { event ->
                VisibilityPolicy.projectSlot(event, asViewer = asViewer, grant = grant)
            }
            val projectedEvents = projected.map { it.event }
            val commentsAllowed = projected.associate { it.event.id to it.commentsAllowed }
            val counts = projectedEvents.associate { event ->
                val allowed = commentsAllowed[event.id] == true
                event.id to if (allowed) {
                    comments.count { comment ->
                        when (val target = comment.target) {
                            is CommentTarget.Slot -> target.slotId == event.id
                            is CommentTarget.Day -> false
                        }
                    }
                } else {
                    0
                }
            }
            val dayCount = if (!asViewer || grant == FriendGrant.FULL) {
                comments.count { comment ->
                    when (val target = comment.target) {
                        is CommentTarget.Day -> target.date == day
                        is CommentTarget.Slot -> false
                    }
                }
            } else {
                0
            }
            DaySnapshot(
                note = VisibilityPolicy.projectDayNote(note, asViewer = asViewer, grant = grant),
                events = projectedEvents,
                commentCountBySlotId = counts,
                dayCommentCount = dayCount,
                commentsAllowedBySlotId = commentsAllowed,
            )
        }
    }

    suspend fun setNote(
        day: LocalDate,
        note: String,
    ) {
        val dateIso = CalendarLocalMapper.dateIso(day)
        if (note.isBlank()) {
            dao.deleteNote(dateIso)
        } else {
            dao.upsertNote(DayNoteEntity(dateIso = dateIso, note = note.trim()))
        }
    }

    suspend fun addEvent(
        startAt: Instant,
        endAt: Instant,
        occupancy: EventOccupancy,
        title: String?,
        note: String?,
        visibility: SlotVisibility,
    ): CalendarEvent {
        val event = CalendarEvent(
            id = UUID.randomUUID().toString(),
            startAt = startAt,
            endAt = endAt,
            occupancy = occupancy,
            title = title,
            note = note,
            visibility = visibility,
        )
        dao.upsertSlot(CalendarLocalMapper.toEntity(event))
        return event
    }

    suspend fun removeEvent(eventId: String): Boolean {
        val deleted = dao.deleteSlot(eventId)
        if (deleted > 0) {
            dao.deleteCommentsForTarget(CommentEntity.TARGET_SLOT, eventId)
        }
        return deleted > 0
    }

    suspend fun addComment(
        target: CommentTarget,
        body: String,
    ): Comment {
        val comment = Comment(
            id = UUID.randomUUID().toString(),
            target = target,
            authorName = "Вы",
            body = body.trim(),
            createdAt = Instant.now(),
            isMine = true,
        )
        dao.upsertComment(CalendarLocalMapper.toEntity(comment))
        return comment
    }

    private fun markersForMonth(
        month: YearMonth,
        events: List<CalendarEvent>,
        comments: List<Comment>,
        asViewer: Boolean,
        grant: FriendGrant,
    ): List<DayMarker> {
        val start = month.atDay(1)
        val end = month.atEndOfMonth()
        return start.datesUntil(end.plusDays(1)).map { date ->
            val dayEvents = events.filter { it.startAt.atZone(zone).toLocalDate() == date }
            val commentCount = if (!asViewer || grant == FriendGrant.FULL) {
                comments.count { comment ->
                    when (val target = comment.target) {
                        is CommentTarget.Day -> target.date == date
                        is CommentTarget.Slot -> {
                            val slot = dayEvents.find { it.id == target.slotId }
                            slot != null && slot.visibility == SlotVisibility.FRIENDS
                        }
                    }
                }
            } else {
                0
            }
            DayMarker(
                date = date,
                hasFree = dayEvents.any { it.occupancy == EventOccupancy.FREE },
                hasBusy = dayEvents.any { it.occupancy == EventOccupancy.BUSY },
                commentCount = commentCount,
            )
        }.toList()
    }
}
