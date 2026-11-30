package com.freewhen.feature.calendar.presentation.month

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.freewhen.feature.calendar.presentation.model.MonthUiModel
import com.freewhen.ui.mvi.MviAction
import com.freewhen.ui.mvi.MviEffect
import com.freewhen.ui.mvi.MviIntent
import com.freewhen.ui.mvi.MviState
import com.freewhen.ui.mvi.StatusState
import java.time.LocalDate
import java.time.YearMonth

@Immutable
data class MonthState(
    val month: YearMonth = YearMonth.now(),
    val model: MonthUiModel? = null,
    val status: StatusState<Unit> = StatusState.Idle,
    val errorMessage: String = "",
) : MviState

@Stable
sealed interface MonthIntent : MviIntent {
    data object OnPrevMonth : MonthIntent
    data object OnNextMonth : MonthIntent
    data object OnTodayClick : MonthIntent
    data class OnDayClick(val date: LocalDate) : MonthIntent
}

@Stable
sealed interface MonthAction : MviAction {
    data class SetMonth(val month: YearMonth) : MonthAction
    data object SetLoading : MonthAction
    data class SetModel(val model: MonthUiModel) : MonthAction
    data class SetError(val message: String) : MonthAction
}

@Stable
sealed interface MonthEffect : MviEffect {
    data class OpenDay(val date: LocalDate) : MonthEffect
}
