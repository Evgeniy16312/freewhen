package com.freewhen.feature.calendar.presentation.mvi.intent

import androidx.compose.runtime.Stable
import com.freewhen.ui.mvi.MviIntent

@Stable
internal sealed interface CalendarIntent : MviIntent {
    data object OnAddBusyClick : CalendarIntent
    data object OnAddFreeClick : CalendarIntent
    data class OnDeleteClick(val eventId: String) : CalendarIntent
    data object OnHideErrorAlert : CalendarIntent
}
