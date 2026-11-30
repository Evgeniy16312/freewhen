package com.freewhen.feature.calendar.presentation.model

import androidx.compose.runtime.Immutable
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
    val note: String,
    val isFree: Boolean,
    val commentCount: Int,
    val canComment: Boolean = true,
    val visibilityLabel: String = "",
)

@Immutable
data class CommentUiModel(
    val id: String,
    val authorName: String,
    val body: String,
    val timeLabel: String,
    val isMine: Boolean,
)
