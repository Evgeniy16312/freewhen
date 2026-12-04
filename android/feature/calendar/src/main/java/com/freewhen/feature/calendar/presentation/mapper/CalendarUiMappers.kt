package com.freewhen.feature.calendar.presentation.mapper

import android.content.Context
import com.freewhen.domain.calendar.model.AppNotification
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.DayMarker
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.MeetingParticipant
import com.freewhen.domain.calendar.model.ProposalStatus
import com.freewhen.domain.calendar.model.SlotProposal
import com.freewhen.domain.calendar.model.SlotVisibility
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.model.CommentUiModel
import com.freewhen.feature.calendar.presentation.model.MonthDayUiModel
import com.freewhen.feature.calendar.presentation.model.MonthUiModel
import com.freewhen.feature.calendar.presentation.model.NotificationKind
import com.freewhen.feature.calendar.presentation.model.NotificationUiModel
import com.freewhen.feature.calendar.presentation.model.ParticipantUiModel
import com.freewhen.feature.calendar.presentation.model.ProposalUiModel
import com.freewhen.feature.calendar.presentation.model.SlotUiModel
import dagger.hilt.android.qualifiers.ApplicationContext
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
class CalendarUiMappers @Inject constructor(
    @ApplicationContext private val context: Context,
) {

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
        proposal: SlotProposal? = null,
        participantCount: Int = 0,
        joinedByMe: Boolean = false,
        asViewer: Boolean = false,
    ): SlotUiModel {
        val start = event.startAt.atZone(zone)
        val end = event.endAt.atZone(zone)
        val isMeeting = event.occupancy == EventOccupancy.MEETING
        val range = "${start.format(timeFormatter)} – ${end.format(timeFormatter)}"
        val timeRange = when (event.occupancy) {
            EventOccupancy.FREE ->
                context.getString(R.string.calendar_slot_meta_free, range)
            EventOccupancy.BUSY ->
                context.getString(R.string.calendar_slot_meta_busy, range)
            EventOccupancy.MEETING ->
                context.getString(R.string.calendar_slot_meta_meeting, range)
        }
        return SlotUiModel(
            id = event.id,
            timeRange = timeRange,
            title = event.title.orEmpty().ifBlank {
                when (event.occupancy) {
                    EventOccupancy.FREE -> context.getString(R.string.calendar_free)
                    EventOccupancy.BUSY -> context.getString(R.string.calendar_busy)
                    EventOccupancy.MEETING -> context.getString(R.string.calendar_meeting)
                }
            },
            editTitle = event.title.orEmpty(),
            note = event.note.orEmpty(),
            isFree = event.occupancy == EventOccupancy.FREE,
            isMeeting = isMeeting,
            occupancy = event.occupancy,
            visibility = event.visibility,
            startHour = start.hour.toString().padStart(2, '0'),
            startMinute = start.minute.toString().padStart(2, '0'),
            endHour = end.hour.toString().padStart(2, '0'),
            endMinute = end.minute.toString().padStart(2, '0'),
            commentCount = commentCount,
            canComment = canComment,
            visibilityLabel = visibilityLabel(event.visibility),
            proposalStatusLabel = proposal?.let { proposalStatusLabel(it.status) }.orEmpty(),
            participantCount = participantCount,
            canJoin = asViewer && isMeeting && !joinedByMe,
            joinedByMe = joinedByMe,
        )
    }

    fun visibilityLabel(visibility: SlotVisibility): String =
        when (visibility) {
            SlotVisibility.FRIENDS ->
                context.getString(R.string.calendar_visibility_badge_friends)
            SlotVisibility.FREE_BUSY ->
                context.getString(R.string.calendar_visibility_badge_free_busy)
            SlotVisibility.PRIVATE ->
                context.getString(R.string.calendar_visibility_badge_private)
        }

    fun proposalStatusLabel(status: ProposalStatus): String =
        when (status) {
            ProposalStatus.PROPOSED ->
                context.getString(R.string.calendar_proposal_status_proposed)
            ProposalStatus.CONFIRMED ->
                context.getString(R.string.calendar_proposal_status_confirmed)
            ProposalStatus.DECLINED ->
                context.getString(R.string.calendar_proposal_status_declined)
        }

    fun mapComment(comment: Comment): CommentUiModel =
        CommentUiModel(
            id = comment.id,
            authorName = comment.authorName,
            body = comment.body,
            timeLabel = comment.createdAt.atZone(zone).format(commentTimeFormatter),
            isMine = comment.isMine,
        )

    fun mapProposal(
        proposal: SlotProposal,
        canAct: Boolean,
    ): ProposalUiModel =
        ProposalUiModel(
            id = proposal.id,
            authorName = proposal.authorName,
            body = proposal.body,
            statusLabel = proposalStatusLabel(proposal.status),
            canConfirm = canAct && proposal.status == ProposalStatus.PROPOSED,
            canDecline = canAct && proposal.status == ProposalStatus.PROPOSED,
        )

    fun mapParticipant(participant: MeetingParticipant): ParticipantUiModel =
        ParticipantUiModel(
            id = participant.id,
            displayName = participant.displayName,
            isMe = participant.isMe,
        )

    fun mapNotification(notification: AppNotification): NotificationUiModel =
        NotificationUiModel(
            id = notification.id,
            title = notification.title,
            body = notification.body,
            timeLabel = notification.createdAt.atZone(zone).format(commentTimeFormatter),
            isRead = notification.isRead,
            kind = inferNotificationKind(notification.title),
        )

    private fun inferNotificationKind(title: String): NotificationKind {
        val normalized = title.lowercase(locale)
        return when {
            "предложен" in normalized -> NotificationKind.PROPOSAL
            "встреч" in normalized || "присоединил" in normalized -> NotificationKind.MEETING
            else -> NotificationKind.OTHER
        }
    }

    fun formatDayTitle(date: LocalDate): String {
        val dayOfWeek = date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
        val dayMonth = date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
        return "$dayOfWeek, $dayMonth".replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
    }
}
