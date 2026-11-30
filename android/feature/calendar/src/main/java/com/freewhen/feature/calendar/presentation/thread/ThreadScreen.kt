package com.freewhen.feature.calendar.presentation.thread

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.model.CommentUiModel
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.mvi.ObserveAsEvents
import com.freewhen.ui.mvi.StatusState

@Composable
fun ThreadScreen(
    viewModel: ThreadViewModel = hiltViewModel(),
) {
    val state = viewModel.viewState
    val navigator = LocalNavigator.current

    ObserveAsEvents(viewModel.effect) { effect ->
        when (effect) {
            ThreadEffect.NavigateBack -> navigator.navigateUp()
        }
    }

    val handlers = remember(viewModel) {
        ThreadHandlers(
            onBack = { viewModel.onIntent(ThreadIntent.OnBack) },
            onDraft = { viewModel.onIntent(ThreadIntent.OnDraftChanged(it)) },
            onSend = { viewModel.onIntent(ThreadIntent.OnSend) },
        )
    }

    FreeWhenScaffold {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(FreeWhenColors.Background)
                .padding(it)
                .padding(Size.dp16),
            verticalArrangement = Arrangement.spacedBy(Size.dp12),
        ) {
            TextButton(onClick = handlers.onBack) {
                Text(stringResource(R.string.calendar_back), color = FreeWhenColors.Olive)
            }
            Text(
                text = state.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Ink,
            )

            if (state.status is StatusState.Loading && state.comments.isEmpty()) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = FreeWhenColors.Olive,
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Size.dp8),
            ) {
                items(state.comments, key = { it.id }) { comment ->
                    CommentBubble(comment)
                }
            }

            if (state.errorMessage.isNotBlank()) {
                Text(text = state.errorMessage, color = FreeWhenColors.Danger)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Size.dp8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = state.draft,
                    onValueChange = handlers.onDraft,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(stringResource(R.string.calendar_comment_hint)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FreeWhenColors.Olive,
                        unfocusedBorderColor = FreeWhenColors.Line,
                        cursorColor = FreeWhenColors.Olive,
                        focusedTextColor = FreeWhenColors.Ink,
                        unfocusedTextColor = FreeWhenColors.Ink,
                    ),
                )
                Button(
                    onClick = handlers.onSend,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FreeWhenColors.Olive,
                        contentColor = FreeWhenColors.OnOlive,
                    ),
                ) {
                    Text(stringResource(R.string.calendar_send))
                }
            }
        }
    }
}

@Composable
private fun CommentBubble(comment: CommentUiModel) {
    val bg = if (comment.isMine) FreeWhenColors.OliveMuted else FreeWhenColors.Surface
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
                text = comment.authorName,
                fontWeight = FontWeight.SemiBold,
                color = FreeWhenColors.Ink,
            )
            Text(
                text = comment.timeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = FreeWhenColors.Ink.copy(alpha = 0.55f),
            )
        }
        Text(text = comment.body, color = FreeWhenColors.Ink)
    }
}

private data class ThreadHandlers(
    val onBack: () -> Unit,
    val onDraft: (String) -> Unit,
    val onSend: () -> Unit,
)
