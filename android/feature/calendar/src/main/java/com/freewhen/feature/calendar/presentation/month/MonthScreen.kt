package com.freewhen.feature.calendar.presentation.month

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.feature.calendar.R
import com.freewhen.navigation.NavRoutes
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.designsystem.FreeWhenMetaChip
import com.freewhen.ui.designsystem.FreeWhenMonthDayCell
import com.freewhen.ui.designsystem.FreeWhenMonthPagerHeader
import com.freewhen.ui.designsystem.FreeWhenNavHeader
import com.freewhen.ui.designsystem.FreeWhenPrimaryButton
import com.freewhen.ui.designsystem.FreeWhenWeekdayRow
import com.freewhen.ui.designsystem.MonthScreenShimmer
import com.freewhen.ui.mvi.ObserveAsEvents
import com.freewhen.ui.mvi.StatusState
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthScreen(
    viewModel: MonthViewModel = hiltViewModel(),
) {
    val state = viewModel.viewState
    val navigator = LocalNavigator.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onIntent(MonthIntent.OnResumeRefresh)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    ObserveAsEvents(viewModel.effect) { effect ->
        when (effect) {
            is MonthEffect.OpenDay -> {
                val dateIso = effect.date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                val friendId = effect.friendId
                val friendName = effect.friendName
                val grant = effect.grant
                if (friendId != null && friendName != null && grant != null) {
                    navigator.navigate(
                        NavRoutes.friendDay(
                            friendId = friendId,
                            dateIso = dateIso,
                            friendName = friendName,
                            grant = grant.name,
                        ),
                    )
                } else {
                    navigator.navigate(NavRoutes.day(dateIso))
                }
            }
            MonthEffect.NavigateBack -> navigator.navigateUp()
            is MonthEffect.OpenCommonWindow ->
                navigator.navigate(NavRoutes.commonWindow(effect.preselectFriendId))
        }
    }

    val handlers = remember(viewModel) {
        MonthHandlers(
            onPrev = { viewModel.onIntent(MonthIntent.OnPrevMonth) },
            onNext = { viewModel.onIntent(MonthIntent.OnNextMonth) },
            onToday = { viewModel.onIntent(MonthIntent.OnTodayClick) },
            onDay = { viewModel.onIntent(MonthIntent.OnDayClick(it)) },
            onRefresh = { viewModel.onIntent(MonthIntent.OnRefresh) },
            onBack = { viewModel.onIntent(MonthIntent.OnBack) },
            onCommonWindow = { viewModel.onIntent(MonthIntent.OnCommonWindowClick) },
        )
    }

    val todayLabel = stringResource(
        R.string.calendar_today_chip,
        java.time.LocalDate.now()
            .format(DateTimeFormatter.ofPattern("d MMM", Locale("ru"))),
    )
    val grantChip = when (state.grant) {
        FriendGrant.FULL -> stringResource(R.string.calendar_grant_chip_full)
        FriendGrant.FREE_BUSY -> stringResource(R.string.calendar_grant_chip_free_busy)
        FriendGrant.NONE -> stringResource(R.string.friends_grant_none)
    }

    FreeWhenScaffold(
        containerColor = Color.Transparent,
        topBar = {},
        errorMessage = state.errorMessage,
        errorEpoch = state.errorEpoch,
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = handlers.onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Size.dp16)
                    .padding(top = Size.dp8, bottom = Size.dp16),
                verticalArrangement = Arrangement.spacedBy(Size.dp12),
            ) {
                if (state.isViewer) {
                    FreeWhenNavHeader(
                        title = state.friendName
                            ?: state.screenTitle.ifBlank {
                                stringResource(R.string.calendar_month_title)
                            },
                        onBack = handlers.onBack,
                    )
                    FreeWhenMetaChip(text = grantChip)
                    Text(
                        text = stringResource(R.string.calendar_viewer_hint),
                        color = FreeWhenColors.Ink.copy(alpha = 0.55f),
                    )
                    FreeWhenPrimaryButton(
                        label = stringResource(
                            R.string.common_window_with_friend_named,
                            state.friendName.orEmpty(),
                        ),
                        onClick = handlers.onCommonWindow,
                    )
                } else {
                    // Title + theme live in MainScreen FreeWhenTopBar (status-bar safe).
                    FreeWhenMetaChip(
                        text = todayLabel,
                        onClick = handlers.onToday,
                    )
                }

                FreeWhenMonthPagerHeader(
                    title = state.model?.title.orEmpty(),
                    onPrev = handlers.onPrev,
                    onNext = handlers.onNext,
                )

                FreeWhenWeekdayRow(
                    labels = state.model?.weekDays ?: emptyList(),
                )

                if (state.status is StatusState.Loading && state.model == null) {
                    MonthScreenShimmer()
                } else {
                    state.model?.let { model ->
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(7),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            contentPadding = PaddingValues(bottom = Size.dp8),
                            horizontalArrangement = Arrangement.spacedBy(Size.dp4),
                            verticalArrangement = Arrangement.spacedBy(Size.dp4),
                        ) {
                            items(model.days) { day ->
                                FreeWhenMonthDayCell(
                                    dayNumber = day.date?.dayOfMonth?.toString(),
                                    isToday = day.isToday,
                                    hasFree = day.hasFree,
                                    hasBusy = day.hasBusy,
                                    onClick = day.date?.let { date -> { handlers.onDay(date) } },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class MonthHandlers(
    val onPrev: () -> Unit,
    val onNext: () -> Unit,
    val onToday: () -> Unit,
    val onDay: (java.time.LocalDate) -> Unit,
    val onRefresh: () -> Unit,
    val onBack: () -> Unit,
    val onCommonWindow: () -> Unit,
)
