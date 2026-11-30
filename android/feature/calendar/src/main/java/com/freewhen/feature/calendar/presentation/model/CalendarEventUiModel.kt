package com.freewhen.feature.calendar.presentation.model

import androidx.compose.runtime.Immutable

@Immutable
internal data class CalendarEventUiModel(
    val id: String,
    val timeRange: String,
    val title: String,
    val note: String,
    val isFree: Boolean,
)
