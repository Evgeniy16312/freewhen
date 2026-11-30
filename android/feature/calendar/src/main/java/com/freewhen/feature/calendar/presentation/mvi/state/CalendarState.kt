package com.freewhen.feature.calendar.presentation.mvi.state

import androidx.compose.runtime.Immutable
import com.freewhen.feature.calendar.presentation.model.CalendarEventUiModel
import com.freewhen.ui.mvi.MviState
import com.freewhen.ui.mvi.StatusState

@Immutable
internal data class CalendarState(
    val dayLabel: String = "",
    val events: List<CalendarEventUiModel> = emptyList(),
    val status: StatusState<Unit> = StatusState.Idle,
    val isErrorAlertVisible: Boolean = false,
    val errorMessage: String = "",
) : MviState
