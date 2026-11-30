package com.freewhen.feature.calendar.presentation.mvi.action

import androidx.compose.runtime.Stable
import com.freewhen.feature.calendar.presentation.model.CalendarEventUiModel
import com.freewhen.ui.mvi.MviAction

@Stable
internal sealed interface CalendarAction : MviAction {
    data class SetDayLabel(val label: String) : CalendarAction
    data object SetLoading : CalendarAction
    data class SetEvents(val events: List<CalendarEventUiModel>) : CalendarAction
    data class SetError(val message: String) : CalendarAction
    data object HideErrorAlert : CalendarAction
}
