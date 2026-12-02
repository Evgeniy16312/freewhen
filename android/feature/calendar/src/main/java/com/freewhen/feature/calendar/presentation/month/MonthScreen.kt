package com.freewhen.feature.calendar.presentation.month

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.model.MonthDayUiModel
import com.freewhen.navigation.NavRoutes
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.components.FreeWhenTopBar
import com.freewhen.ui.designsystem.FreeWhenBackIconButton
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.mvi.ObserveAsEvents
import com.freewhen.ui.mvi.StatusState
import java.time.format.DateTimeFormatter

@Composable
fun MonthScreen(
    viewModel: MonthViewModel = hiltViewModel(),
) {
    val state = viewModel.viewState
    val navigator = LocalNavigator.current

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
        }
    }

    val handlers = remember(viewModel) {
        MonthHandlers(
            onPrev = { viewModel.onIntent(MonthIntent.OnPrevMonth) },
            onNext = { viewModel.onIntent(MonthIntent.OnNextMonth) },
            onToday = { viewModel.onIntent(MonthIntent.OnTodayClick) },
            onDay = { viewModel.onIntent(MonthIntent.OnDayClick(it)) },
            onBack = { viewModel.onIntent(MonthIntent.OnBack) },
        )
    }

    FreeWhenScaffold(
        containerColor = Color.Transparent,
        topBar = {
            if (state.isViewer) {
                FreeWhenTopBar(
                    navigationIcon = {
                        FreeWhenBackIconButton(onClick = handlers.onBack)
                    },
                    actions = null,
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .padding(it)
                .padding(Size.dp16),
            verticalArrangement = Arrangement.spacedBy(Size.dp12),
        ) {
            Text(
                text = state.screenTitle.ifBlank { stringResource(R.string.calendar_month_title) },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Ink,
            )

            if (state.isViewer) {
                Text(
                    text = stringResource(R.string.calendar_viewer_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FreeWhenColors.Ink.copy(alpha = 0.6f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = handlers.onPrev) {
                    Text("‹", color = FreeWhenColors.Olive, style = MaterialTheme.typography.headlineSmall)
                }
                Text(
                    text = state.model?.title.orEmpty(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = FreeWhenColors.Ink,
                )
                TextButton(onClick = handlers.onNext) {
                    Text("›", color = FreeWhenColors.Olive, style = MaterialTheme.typography.headlineSmall)
                }
            }

            TextButton(onClick = handlers.onToday) {
                Text(stringResource(R.string.calendar_today), color = FreeWhenColors.Olive)
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                (state.model?.weekDays ?: emptyList()).forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = FreeWhenColors.Ink.copy(alpha = 0.55f),
                    )
                }
            }

            if (state.status is StatusState.Loading && state.model == null) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = FreeWhenColors.Olive,
                )
            }

            state.model?.let { model ->
                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Size.dp4),
                    verticalArrangement = Arrangement.spacedBy(Size.dp4),
                ) {
                    items(model.days) { day ->
                        DayCell(day = day, onClick = handlers.onDay)
                    }
                }
            }

            if (state.errorMessage.isNotBlank()) {
                Text(text = state.errorMessage, color = FreeWhenColors.Danger)
            }
        }
    }
}

@Composable
private fun DayCell(
    day: MonthDayUiModel,
    onClick: (java.time.LocalDate) -> Unit,
) {
    val date = day.date
    val shape = RoundedCornerShape(Size.dp12)
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(
                when {
                    date == null -> FreeWhenColors.Background
                    day.isToday -> FreeWhenColors.OliveMuted
                    else -> FreeWhenColors.Surface
                },
            )
            .then(
                if (day.isToday) {
                    Modifier.border(Size.dp1, FreeWhenColors.Olive, shape)
                } else {
                    Modifier
                },
            )
            .then(
                if (date != null) {
                    Modifier.clickable { onClick(date) }
                } else {
                    Modifier
                },
            )
            .padding(Size.dp4),
        contentAlignment = Alignment.Center,
    ) {
        if (date != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = date.dayOfMonth.toString(),
                    color = FreeWhenColors.Ink,
                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(Size.dp4))
                Row(horizontalArrangement = Arrangement.spacedBy(Size.dp4)) {
                    if (day.hasBusy) {
                        Box(
                            modifier = Modifier
                                .size(Size.dp4)
                                .clip(CircleShape)
                                .background(FreeWhenColors.Busy),
                        )
                    }
                    if (day.hasFree) {
                        Box(
                            modifier = Modifier
                                .size(Size.dp4)
                                .clip(CircleShape)
                                .background(FreeWhenColors.Olive),
                        )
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
    val onBack: () -> Unit,
)
