package com.freewhen.feature.calendar.presentation.month

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.freewhen.domain.calendar.model.FriendGrant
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
    val isViewer: Boolean = false,
    val friendId: String? = null,
    val friendName: String? = null,
    val grant: FriendGrant = FriendGrant.FULL,
    val screenTitle: String = "",
    val status: StatusState<Unit> = StatusState.Idle,
    val isRefreshing: Boolean = false,
    val errorMessage: String = "",
    val errorEpoch: Int = 0,
) : MviState

@Stable
sealed interface MonthIntent : MviIntent {
    data object OnPrevMonth : MonthIntent
    data object OnNextMonth : MonthIntent
    data object OnTodayClick : MonthIntent
    data class OnDayClick(val date: LocalDate) : MonthIntent
    data object OnRefresh : MonthIntent
    data object OnResumeRefresh : MonthIntent
    data object OnBack : MonthIntent
    data object OnCommonWindowClick : MonthIntent
}

@Stable
sealed interface MonthAction : MviAction {
    data class SetViewer(
        val friendId: String,
        val friendName: String,
        val screenTitle: String,
        val grant: FriendGrant,
    ) : MonthAction

    data class SetOwnerTitle(val screenTitle: String) : MonthAction
    data class SetMonth(val month: YearMonth) : MonthAction
    data object SetLoading : MonthAction
    data class SetRefreshing(val refreshing: Boolean) : MonthAction
    data class SetModel(val model: MonthUiModel) : MonthAction
    data class SetError(val message: String) : MonthAction
}

@Stable
sealed interface MonthEffect : MviEffect {
    data class OpenDay(
        val date: LocalDate,
        val friendId: String? = null,
        val friendName: String? = null,
        val grant: FriendGrant? = null,
    ) : MonthEffect

    data object NavigateBack : MonthEffect

    data class OpenCommonWindow(
        val preselectFriendId: String,
    ) : MonthEffect
}
