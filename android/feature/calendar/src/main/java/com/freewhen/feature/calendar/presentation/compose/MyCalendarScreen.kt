package com.freewhen.feature.calendar.presentation.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.uikit.Size
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.CalendarViewModel
import com.freewhen.feature.calendar.presentation.model.CalendarEventUiModel
import com.freewhen.feature.calendar.presentation.mvi.intent.CalendarIntent
import com.freewhen.feature.calendar.presentation.mvi.state.CalendarState
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.mvi.StatusState

@Composable
fun MyCalendarScreen() {
    InternalMyCalendarScreen()
}

@Composable
internal fun InternalMyCalendarScreen(
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state = viewModel.viewState
    val eventHandlers = remember(viewModel) {
        CalendarEventHandlers(
            onAddBusyClick = { viewModel.onIntent(CalendarIntent.OnAddBusyClick) },
            onAddFreeClick = { viewModel.onIntent(CalendarIntent.OnAddFreeClick) },
            onDeleteClick = { viewModel.onIntent(CalendarIntent.OnDeleteClick(it)) },
            onHideErrorAlert = { viewModel.onIntent(CalendarIntent.OnHideErrorAlert) },
        )
    }

    MyCalendarContent(
        state = state,
        onAddBusyClick = eventHandlers.onAddBusyClick,
        onAddFreeClick = eventHandlers.onAddFreeClick,
        onDeleteClick = eventHandlers.onDeleteClick,
        onHideErrorAlert = eventHandlers.onHideErrorAlert,
    )
}

@Composable
private fun MyCalendarContent(
    state: CalendarState,
    onAddBusyClick: () -> Unit,
    onAddFreeClick: () -> Unit,
    onDeleteClick: (String) -> Unit,
    onHideErrorAlert: () -> Unit,
) {
    FreeWhenScaffold {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(FreeWhenColors.Background)
                .padding(it)
                .padding(Size.dp16)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Size.dp16),
        ) {
            Text(
                text = stringResource(R.string.calendar_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Ink,
            )
            if (state.dayLabel.isNotBlank()) {
                Text(
                    text = state.dayLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = FreeWhenColors.Ink.copy(alpha = 0.7f),
                )
            }

            if (state.status is StatusState.Loading && state.events.isEmpty()) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = FreeWhenColors.Olive,
                )
            }

            if (state.events.isEmpty() && state.status !is StatusState.Loading) {
                Text(
                    text = stringResource(R.string.calendar_empty),
                    color = FreeWhenColors.Ink.copy(alpha = 0.75f),
                )
            }

            state.events.forEach { event ->
                EventCard(
                    event = event,
                    onDeleteClick = onDeleteClick,
                )
            }

            Spacer(modifier = Modifier.height(Size.dp8))

            Button(
                onClick = onAddBusyClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FreeWhenColors.Busy,
                    contentColor = FreeWhenColors.Ink,
                ),
            ) {
                Text(stringResource(R.string.calendar_add_busy))
            }

            Button(
                onClick = onAddFreeClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FreeWhenColors.Olive,
                    contentColor = FreeWhenColors.OnOlive,
                ),
            ) {
                Text(stringResource(R.string.calendar_add_free))
            }

            if (state.isErrorAlertVisible) {
                Text(
                    text = state.errorMessage,
                    color = FreeWhenColors.Danger,
                )
                TextButton(onClick = onHideErrorAlert) {
                    Text("OK")
                }
            }
        }
    }
}

@Composable
private fun EventCard(
    event: CalendarEventUiModel,
    onDeleteClick: (String) -> Unit,
) {
    val shape = RoundedCornerShape(Size.dp12)
    val background = if (event.isFree) FreeWhenColors.OliveMuted else FreeWhenColors.Busy
    val borderColor = if (event.isFree) FreeWhenColors.Olive else FreeWhenColors.Line

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(background)
            .border(width = Size.dp1, color = borderColor, shape = shape)
            .padding(Size.dp16),
        verticalArrangement = Arrangement.spacedBy(Size.dp8),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = event.timeRange,
                fontWeight = FontWeight.SemiBold,
                color = FreeWhenColors.Ink,
            )
            Text(
                text = if (event.isFree) {
                    stringResource(R.string.calendar_free_label)
                } else {
                    stringResource(R.string.calendar_busy_label)
                },
                color = if (event.isFree) FreeWhenColors.Olive else FreeWhenColors.Ink.copy(alpha = 0.7f),
                fontWeight = FontWeight.Medium,
            )
        }
        Text(
            text = event.title,
            color = FreeWhenColors.Ink,
        )
        if (event.note.isNotBlank()) {
            Text(
                text = event.note,
                color = FreeWhenColors.Ink.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        OutlinedButton(
            onClick = { onDeleteClick(event.id) },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = FreeWhenColors.Ink),
        ) {
            Text(stringResource(R.string.calendar_delete))
        }
    }
}

private data class CalendarEventHandlers(
    val onAddBusyClick: () -> Unit,
    val onAddFreeClick: () -> Unit,
    val onDeleteClick: (String) -> Unit,
    val onHideErrorAlert: () -> Unit,
)
