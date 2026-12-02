package com.freewhen.feature.calendar.presentation.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.uikit.Size
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.model.NotificationUiModel
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.mvi.StatusState

@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val state = viewModel.viewState
    val onMarkRead = remember(viewModel) {
        { viewModel.onIntent(NotificationsIntent.OnMarkRead) }
    }

    FreeWhenScaffold(containerColor = androidx.compose.ui.graphics.Color.Transparent) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color.Transparent)
                .padding(it)
                .padding(Size.dp16),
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
                    TextButton(onClick = onMarkRead) {
                        Text(
                            text = stringResource(R.string.notifications_mark_read),
                            color = FreeWhenColors.Olive,
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.notifications_subtitle),
                color = FreeWhenColors.Ink.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodyMedium,
            )

            if (state.status is StatusState.Loading && state.items.isEmpty()) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = FreeWhenColors.Olive,
                )
            }

            if (state.items.isEmpty() && state.status is StatusState.Success) {
                Text(
                    text = stringResource(R.string.notifications_empty),
                    color = FreeWhenColors.Ink.copy(alpha = 0.55f),
                )
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(Size.dp8)) {
                items(state.items, key = { it.id }) { item ->
                    NotificationRow(item)
                }
            }

            if (state.errorMessage.isNotBlank()) {
                Text(text = state.errorMessage, color = FreeWhenColors.Danger)
            }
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
