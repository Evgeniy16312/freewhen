package com.freewhen.feature.calendar.presentation.mapper

import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.DayMarker
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.SlotVisibility
import com.freewhen.feature.calendar.presentation.model.CommentUiModel
import com.freewhen.feature.calendar.presentation.model.MonthDayUiModel
import com.freewhen.feature.calendar.presentation.model.MonthUiModel
import com.freewhen.feature.calendar.presentation.model.SlotUiModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalendarUiMappers @Inject constructor() {

    private val zone = ZoneId.systemDefault()
    private val locale = Locale("ru")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val monthFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", locale)
    private val commentTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun mapMonth(
        month: YearMonth,
        markers: List<DayMarker>,
        weekDayLabels: List<String>,
    ): MonthUiModel {
        val byDate = markers.associateBy { it.date }
        val first = month.atDay(1)
        val shift = (first.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
        val totalCells = shift + month.lengthOfMonth()
        val rows = ((totalCells + 6) / 7) * 7
        val today = LocalDate.now(zone)
        val days = (0 until rows).map { index ->
            val dayIndex = index - shift + 1
            if (dayIndex in 1..month.lengthOfMonth()) {
                val date = month.atDay(dayIndex)
                val marker = byDate[date]
                MonthDayUiModel(
                    date = date,
                    isToday = date == today,
                    hasFree = marker?.hasFree == true,
                    hasBusy = marker?.hasBusy == true,
                    commentCount = marker?.commentCount ?: 0,
                )
            } else {
                MonthDayUiModel(
                    date = null,
                    isToday = false,
                    hasFree = false,
                    hasBusy = false,
                    commentCount = 0,
                )
            }
        }
        val title = month.atDay(1).format(monthFormatter).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
        return MonthUiModel(
            month = month,
            title = title,
            weekDays = weekDayLabels,
            days = days,
        )
    }

    fun mapSlot(
        event: CalendarEvent,
        commentCount: Int,
        canComment: Boolean = true,
    ): SlotUiModel {
        val start = event.startAt.atZone(zone)
        val end = event.endAt.atZone(zone)
        return SlotUiModel(
            id = event.id,
            timeRange = "${start.format(timeFormatter)}–${end.format(timeFormatter)}",
            title = event.title.orEmpty().ifBlank {
                when (event.occupancy) {
                    EventOccupancy.FREE -> "Свободен"
                    EventOccupancy.BUSY -> "Занят"
                }
            },
            note = event.note.orEmpty(),
            isFree = event.occupancy == EventOccupancy.FREE,
            commentCount = commentCount,
            canComment = canComment,
            visibilityLabel = visibilityLabel(event.visibility),
        )
    }

    fun visibilityLabel(visibility: SlotVisibility): String =
        when (visibility) {
            SlotVisibility.FRIENDS -> "друзьям"
            SlotVisibility.FREE_BUSY -> "free/busy"
            SlotVisibility.PRIVATE -> "приватно"
        }

    fun mapComment(comment: Comment): CommentUiModel =
        CommentUiModel(
            id = comment.id,
            authorName = comment.authorName,
            body = comment.body,
            timeLabel = comment.createdAt.atZone(zone).format(commentTimeFormatter),
            isMine = comment.isMine,
        )

    fun formatDayTitle(date: LocalDate): String {
        val dayOfWeek = date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
        val dayMonth = date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
        return "$dayOfWeek, $dayMonth".replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
    }
}
