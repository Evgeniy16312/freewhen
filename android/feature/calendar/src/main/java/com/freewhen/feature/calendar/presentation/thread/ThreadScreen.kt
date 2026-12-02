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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.model.CommentUiModel
import com.freewhen.feature.calendar.presentation.model.ParticipantUiModel
import com.freewhen.feature.calendar.presentation.model.ProposalUiModel
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.components.FreeWhenTopBar
import com.freewhen.ui.designsystem.FreeWhenBackIconButton
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.designsystem.ThreadScreenShimmer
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
            onConfirm = { viewModel.onIntent(ThreadIntent.OnConfirmProposal(it)) },
            onDecline = { viewModel.onIntent(ThreadIntent.OnDeclineProposal(it)) },
            onJoin = { viewModel.onIntent(ThreadIntent.OnJoinMeeting) },
        )
    }

    FreeWhenScaffold(
        containerColor = Color.Transparent,
        topBar = {
            FreeWhenTopBar(
                navigationIcon = {
                    FreeWhenBackIconButton(onClick = handlers.onBack)
                },
                actions = null,
            )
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
                text = state.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Ink,
            )

            if (state.status is StatusState.Loading && state.comments.isEmpty()) {
                ThreadScreenShimmer(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Size.dp8),
                ) {
                    if (state.proposals.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.calendar_proposals),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = FreeWhenColors.Ink,
                            )
                        }
                        items(state.proposals, key = { it.id }) { proposal ->
                            ProposalCard(
                                proposal = proposal,
                                onConfirm = { handlers.onConfirm(proposal.id) },
                                onDecline = { handlers.onDecline(proposal.id) },
                            )
                        }
                    }
                    if (state.participants.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.calendar_participants),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = FreeWhenColors.Ink,
                                modifier = Modifier.padding(top = Size.dp8),
                            )
                        }
                        items(state.participants, key = { it.id }) { participant ->
                            ParticipantRow(participant)
                        }
                    }
                    items(state.comments, key = { it.id }) { comment ->
                        CommentBubble(comment)
                    }
                }
            }

            if (state.canJoin) {
                Button(
                    onClick = handlers.onJoin,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FreeWhenColors.Olive,
                        contentColor = FreeWhenColors.OnOlive,
                    ),
                ) {
                    Text(stringResource(R.string.calendar_join_meeting))
                }
            } else if (state.joinedByMe) {
                Text(
                    text = stringResource(R.string.calendar_joined),
                    color = FreeWhenColors.Olive,
                    style = MaterialTheme.typography.labelLarge,
                )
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
private fun ProposalCard(
    proposal: ProposalUiModel,
    onConfirm: () -> Unit,
    onDecline: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Size.dp12))
            .background(FreeWhenColors.Surface)
            .padding(Size.dp12),
        verticalArrangement = Arrangement.spacedBy(Size.dp8),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = proposal.authorName,
                fontWeight = FontWeight.SemiBold,
                color = FreeWhenColors.Ink,
            )
            Text(
                text = proposal.statusLabel,
                style = MaterialTheme.typography.labelSmall,
                color = FreeWhenColors.Olive,
            )
        }
        Text(text = proposal.body, color = FreeWhenColors.Ink)
        if (proposal.canConfirm || proposal.canDecline) {
            Row(horizontalArrangement = Arrangement.spacedBy(Size.dp8)) {
                if (proposal.canConfirm) {
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FreeWhenColors.Olive,
                            contentColor = FreeWhenColors.OnOlive,
                        ),
                    ) {
                        Text(stringResource(R.string.calendar_confirm))
                    }
                }
                if (proposal.canDecline) {
                    OutlinedButton(onClick = onDecline) {
                        Text(stringResource(R.string.calendar_decline), color = FreeWhenColors.Danger)
                    }
                }
            }
        }
    }
}

@Composable
private fun ParticipantRow(participant: ParticipantUiModel) {
    Text(
        text = if (participant.isMe) {
            "${participant.displayName} (${stringResource(R.string.calendar_you)})"
        } else {
            participant.displayName
        },
        color = FreeWhenColors.Ink.copy(alpha = 0.8f),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Size.dp8))
            .background(FreeWhenColors.OliveMuted)
            .padding(horizontal = Size.dp12, vertical = Size.dp8),
    )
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
    val onConfirm: (String) -> Unit,
    val onDecline: (String) -> Unit,
    val onJoin: () -> Unit,
)
