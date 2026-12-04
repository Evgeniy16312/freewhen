package com.freewhen.feature.calendar.presentation.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.uikit.Size
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.model.NotificationUiModel
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.designsystem.FreeWhenHeaderActionsRow
import com.freewhen.ui.designsystem.FreeWhenNotificationRow
import com.freewhen.ui.designsystem.FreeWhenSectionLabel
import com.freewhen.ui.designsystem.FreeWhenSelectableRow
import com.freewhen.ui.designsystem.FreeWhenTextAction
import com.freewhen.ui.designsystem.NotificationsScreenShimmer
import com.freewhen.ui.mvi.StatusState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val state = viewModel.viewState
    val handlers = remember(viewModel) {
        NotificationsHandlers(
            onMarkRead = { viewModel.onIntent(NotificationsIntent.OnMarkRead) },
            onDismissFilter = { viewModel.onIntent(NotificationsIntent.OnFilterDismiss) },
            onSelectFilter = { viewModel.onIntent(NotificationsIntent.OnFilterSelected(it)) },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Size.dp16)
            .padding(top = Size.dp8, bottom = Size.dp16),
        verticalArrangement = Arrangement.spacedBy(Size.dp12),
    ) {
        // Title + filter icon live in MainScreen FreeWhenTopBar.
        FreeWhenHeaderActionsRow {
            Text(
                text = if (state.hasActiveFilter) {
                    stringResource(filterLabelRes(state.filter))
                } else {
                    stringResource(R.string.notifications_subtitle)
                },
                color = FreeWhenColors.Ink.copy(alpha = 0.55f),
                modifier = Modifier.weight(1f),
            )
            FreeWhenTextAction(
                label = stringResource(R.string.notifications_mark_read),
                onClick = handlers.onMarkRead,
                enabled = state.unreadCount > 0,
            )
        }

        if (state.status is StatusState.Loading && state.items.isEmpty()) {
            NotificationsScreenShimmer()
        } else {
            val visible = state.filteredItems
            when {
                state.items.isEmpty() && state.status is StatusState.Success ->
                    Text(
                        text = stringResource(R.string.notifications_empty),
                        color = FreeWhenColors.Ink.copy(alpha = 0.55f),
                    )
                visible.isEmpty() ->
                    Text(
                        text = stringResource(R.string.notifications_filter_empty),
                        color = FreeWhenColors.Ink.copy(alpha = 0.55f),
                    )
                else ->
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Size.dp8),
                    ) {
                        items(visible, key = { it.id }) { item ->
                            NotificationItem(item)
                        }
                    }
            }
        }

        if (state.errorMessage.isNotBlank()) {
            Text(text = state.errorMessage, color = FreeWhenColors.Danger)
        }
    }

    if (state.showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = handlers.onDismissFilter,
            sheetState = sheetState,
            containerColor = FreeWhenColors.Surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Size.dp16)
                    .padding(bottom = Size.dp24),
                verticalArrangement = Arrangement.spacedBy(Size.dp8),
            ) {
                FreeWhenSectionLabel(
                    text = stringResource(R.string.notifications_filter_title),
                    modifier = Modifier.padding(bottom = Size.dp4),
                )
                NotificationsFilter.entries.forEach { option ->
                    FreeWhenSelectableRow(
                        title = stringResource(filterLabelRes(option)),
                        subtitle = "",
                        selected = state.filter == option,
                        onClick = { handlers.onSelectFilter(option) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationItem(item: NotificationUiModel) {
    FreeWhenNotificationRow(
        title = item.title,
        subtitle = listOf(item.body, item.timeLabel)
            .filter { it.isNotBlank() }
            .joinToString(" · "),
        unread = !item.isRead,
        onClick = {},
    )
}

private fun filterLabelRes(filter: NotificationsFilter): Int =
    when (filter) {
        NotificationsFilter.ALL -> R.string.notifications_filter_all
        NotificationsFilter.UNREAD -> R.string.notifications_filter_unread
        NotificationsFilter.PROPOSALS -> R.string.notifications_filter_proposals
        NotificationsFilter.MEETINGS -> R.string.notifications_filter_meetings
    }

private data class NotificationsHandlers(
    val onMarkRead: () -> Unit,
    val onDismissFilter: () -> Unit,
    val onSelectFilter: (NotificationsFilter) -> Unit,
)
