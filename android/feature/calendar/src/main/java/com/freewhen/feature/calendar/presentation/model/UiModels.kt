package com.freewhen.feature.calendar.presentation.model

import androidx.compose.runtime.Immutable
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.SlotVisibility
import java.time.LocalDate
import java.time.YearMonth

@Immutable
data class MonthDayUiModel(
    val date: LocalDate?,
    val isToday: Boolean,
    val hasFree: Boolean,
    val hasBusy: Boolean,
    val commentCount: Int,
)

@Immutable
data class MonthUiModel(
    val month: YearMonth,
    val title: String,
    val weekDays: List<String>,
    val days: List<MonthDayUiModel>,
)

@Immutable
data class SlotUiModel(
    val id: String,
    val timeRange: String,
    val title: String,
    /** Stored title without occupancy fallback — for edit form. */
    val editTitle: String = "",
    val note: String,
    val isFree: Boolean,
    val isMeeting: Boolean = false,
    val occupancy: EventOccupancy = EventOccupancy.BUSY,
    val visibility: SlotVisibility = SlotVisibility.FRIENDS,
    val startHour: String = "19",
    val startMinute: String = "00",
    val endHour: String = "21",
    val endMinute: String = "00",
    val commentCount: Int,
    val canComment: Boolean = true,
    val visibilityLabel: String = "",
    val proposalStatusLabel: String = "",
    val participantCount: Int = 0,
    val canJoin: Boolean = false,
    val joinedByMe: Boolean = false,
)

@Immutable
data class CommentUiModel(
    val id: String,
    val authorName: String,
    val body: String,
    val timeLabel: String,
    val isMine: Boolean,
)

@Immutable
data class ProposalUiModel(
    val id: String,
    val authorName: String,
    val body: String,
    val statusLabel: String,
    val canConfirm: Boolean,
    val canDecline: Boolean,
)

@Immutable
data class ParticipantUiModel(
    val id: String,
    val displayName: String,
    val isMe: Boolean,
)

enum class NotificationKind {
    PROPOSAL,
    MEETING,
    OTHER,
}

@Immutable
data class NotificationUiModel(
    val id: String,
    val title: String,
    val body: String,
    val timeLabel: String,
    val isRead: Boolean,
    val kind: NotificationKind = NotificationKind.OTHER,
)
