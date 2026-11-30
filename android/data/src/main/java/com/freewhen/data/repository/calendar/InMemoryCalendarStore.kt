package com.freewhen.data.repository.calendar

import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.model.DayMarker
import com.freewhen.domain.calendar.model.EventOccupancy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InMemoryCalendarStore @Inject constructor() {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val seededEvents: List<CalendarEvent> = buildSeedEvents()
    private val _events = MutableStateFlow(seededEvents)
    private val _dayNotes = MutableStateFlow(seedNotes())
    private val _comments = MutableStateFlow(buildSeedComments(seededEvents))

    val events: StateFlow<List<CalendarEvent>> = _events.asStateFlow()
    val dayNotes: StateFlow<Map<LocalDate, String>> = _dayNotes.asStateFlow()
    val comments: StateFlow<List<Comment>> = _comments.asStateFlow()

    fun markersForMonth(month: YearMonth): List<DayMarker> {
        val start = month.atDay(1)
        val end = month.atEndOfMonth()
        return start.datesUntil(end.plusDays(1)).map { date ->
            val dayEvents = eventsForDay(date)
            val commentCount = _comments.value.count { comment ->
                when (val target = comment.target) {
                    is CommentTarget.Day -> target.date == date
                    is CommentTarget.Slot -> dayEvents.any { it.id == target.slotId }
                }
            }
            DayMarker(
                date = date,
                hasFree = dayEvents.any { it.occupancy == EventOccupancy.FREE },
                hasBusy = dayEvents.any { it.occupancy == EventOccupancy.BUSY },
                commentCount = commentCount,
            )
        }.toList()
    }

    fun eventsForDay(day: LocalDate): List<CalendarEvent> =
        _events.value
            .filter { event -> event.startAt.atZone(zone).toLocalDate() == day }
            .sortedBy { it.startAt }

    fun noteForDay(day: LocalDate): String = _dayNotes.value[day].orEmpty()

    fun setNote(
        day: LocalDate,
        note: String,
    ) {
        _dayNotes.update { current ->
            if (note.isBlank()) current - day else current + (day to note.trim())
        }
    }

    fun addEvent(
        startAt: Instant,
        endAt: Instant,
        occupancy: EventOccupancy,
        title: String?,
        note: String?,
    ): CalendarEvent {
        val event = CalendarEvent(
            id = UUID.randomUUID().toString(),
            startAt = startAt,
            endAt = endAt,
            occupancy = occupancy,
            title = title,
            note = note,
        )
        _events.update { it + event }
        return event
    }

    fun removeEvent(eventId: String): Boolean {
        var removed = false
        _events.update { current ->
            val next = current.filterNot { it.id == eventId }
            removed = next.size != current.size
            next
        }
        if (removed) {
            _comments.update { list ->
                list.filterNot { comment ->
                    when (val target = comment.target) {
                        is CommentTarget.Slot -> target.slotId == eventId
                        is CommentTarget.Day -> false
                    }
                }
            }
        }
        return removed
    }

    fun commentsFor(target: CommentTarget): List<Comment> =
        _comments.value
            .filter { it.target == target }
            .sortedBy { it.createdAt }

    fun addComment(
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
        _comments.update { it + comment }
        return comment
    }

    fun findEvent(eventId: String): CalendarEvent? =
        _events.value.find { it.id == eventId }

    private fun buildSeedEvents(): List<CalendarEvent> {
        val today = LocalDate.now(zone)
        return listOf(
            event(today, 10, 0, 18, 0, EventOccupancy.BUSY, "Работа", null),
            event(today, 19, 0, 21, 0, EventOccupancy.FREE, "Свободен", "можно центр"),
            event(today.plusDays(2), 12, 0, 14, 0, EventOccupancy.BUSY, "Обед с клиентом", null),
            event(today.plusDays(2), 18, 30, 20, 15, EventOccupancy.FREE, "Свободен", null),
        )
    }

    private fun seedNotes(): Map<LocalDate, String> =
        mapOf(LocalDate.now(zone) to "После работы можно центр")

    private fun buildSeedComments(events: List<CalendarEvent>): List<Comment> {
        val today = LocalDate.now(zone)
        val freeSlot = events.first {
            it.occupancy == EventOccupancy.FREE && it.startAt.atZone(zone).toLocalDate() == today
        }
        return listOf(
            Comment(
                id = "c1",
                target = CommentTarget.Slot(freeSlot.id),
                authorName = "Иван",
                body = "давай в 19:30 у метро?",
                createdAt = Instant.now().minusSeconds(3600),
                isMine = false,
            ),
            Comment(
                id = "c2",
                target = CommentTarget.Day(today),
                authorName = "Анна",
                body = "ты сегодня в городе вечером?",
                createdAt = Instant.now().minusSeconds(7200),
                isMine = false,
            ),
        )
    }

    private fun event(
        day: LocalDate,
        startH: Int,
        startM: Int,
        endH: Int,
        endM: Int,
        occupancy: EventOccupancy,
        title: String,
        note: String?,
    ): CalendarEvent =
        CalendarEvent(
            id = UUID.randomUUID().toString(),
            startAt = day.atTime(LocalTime.of(startH, startM)).atZone(zone).toInstant(),
            endAt = day.atTime(LocalTime.of(endH, endM)).atZone(zone).toInstant(),
            occupancy = occupancy,
            title = title,
            note = note,
        )
}
