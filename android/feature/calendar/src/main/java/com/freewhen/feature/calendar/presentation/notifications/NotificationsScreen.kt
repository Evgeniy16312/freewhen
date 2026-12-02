package com.freewhen.feature.calendar.presentation.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.uikit.Size
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.model.NotificationUiModel
import com.freewhen.ui.designsystem.FreeWhenColors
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.notifications_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Ink,
            )
            if (state.unreadCount > 0) {
                TextButton(onClick = handlers.onMarkRead) {
                    Text(
                        text = stringResource(R.string.notifications_mark_read),
                        color = FreeWhenColors.Olive,
                    )
                }
            }
        }
        Text(
            text = if (state.hasActiveFilter) {
                stringResource(filterLabelRes(state.filter))
            } else {
                stringResource(R.string.notifications_subtitle)
            },
            color = FreeWhenColors.Ink.copy(alpha = 0.65f),
            style = MaterialTheme.typography.bodyMedium,
        )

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
                            NotificationRow(item)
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
                verticalArrangement = Arrangement.spacedBy(Size.dp4),
            ) {
                Text(
                    text = stringResource(R.string.notifications_filter_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FreeWhenColors.Ink,
                    modifier = Modifier.padding(bottom = Size.dp8),
                )
                NotificationsFilter.entries.forEach { option ->
                    FilterOptionRow(
                        title = stringResource(filterLabelRes(option)),
                        selected = state.filter == option,
                        onClick = { handlers.onSelectFilter(option) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Size.dp12))
            .clickable(onClick = onClick)
            .background(
                if (selected) FreeWhenColors.OliveMuted else FreeWhenColors.Surface,
            )
            .padding(horizontal = Size.dp12, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) FreeWhenColors.Olive else FreeWhenColors.Ink,
        )
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = FreeWhenColors.Olive,
            )
        }
    }
}

@Composable
private fun NotificationRow(item: NotificationUiModel) {
    val bg = if (item.isRead) FreeWhenColors.Surface else FreeWhenColors.OliveMuted
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Size.dp12))
            .background(bg)
            .padding(Size.dp12),
        verticalArrangement = Arrangement.spacedBy(Size.dp4),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = item.title,
                fontWeight = FontWeight.SemiBold,
                color = FreeWhenColors.Ink,
            )
            Text(
                text = item.timeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = FreeWhenColors.Ink.copy(alpha = 0.55f),
            )
        }
        Text(text = item.body, color = FreeWhenColors.Ink.copy(alpha = 0.85f))
    }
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
