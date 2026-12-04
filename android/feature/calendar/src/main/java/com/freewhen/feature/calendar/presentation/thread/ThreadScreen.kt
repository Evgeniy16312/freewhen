package com.freewhen.feature.calendar.presentation.thread

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.model.CommentUiModel
import com.freewhen.feature.calendar.presentation.model.ParticipantUiModel
import com.freewhen.feature.calendar.presentation.model.ProposalUiModel
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.designsystem.FreeWhenComposer
import com.freewhen.ui.designsystem.FreeWhenIconAction
import com.freewhen.ui.designsystem.FreeWhenMessageBubble
import com.freewhen.ui.designsystem.FreeWhenMetaChip
import com.freewhen.ui.designsystem.FreeWhenPersonRow
import com.freewhen.ui.designsystem.FreeWhenPrimaryButton
import com.freewhen.ui.designsystem.FreeWhenSectionLabel
import com.freewhen.ui.designsystem.FreeWhenSlotCard
import com.freewhen.ui.designsystem.FreeWhenTextAction
import com.freewhen.ui.designsystem.FreeWhenTopBar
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

    val listState = rememberLazyListState()
    LaunchedEffect(
        state.comments.lastOrNull()?.id,
        state.proposals.size,
        state.participants.size,
    ) {
        kotlinx.coroutines.yield()
        val lastIndex = listState.layoutInfo.totalItemsCount - 1
        if (lastIndex >= 0) {
            listState.animateScrollToItem(lastIndex)
        }
    }

    FreeWhenScaffold(
        containerColor = Color.Transparent,
        topBar = {
            FreeWhenTopBar(
                title = state.title.ifBlank {
                    stringResource(R.string.calendar_day_comments)
                },
                navigationIcon = {
                    FreeWhenIconAction(
                        onClick = handlers.onBack,
                        contentDescription = stringResource(R.string.calendar_back),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = null,
                            tint = FreeWhenColors.Ink,
                        )
                    }
                },
                actions = null,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .padding(horizontal = Size.dp16)
                .padding(top = Size.dp8, bottom = Size.dp12),
            verticalArrangement = Arrangement.spacedBy(Size.dp12),
        ) {
            if (state.isSlotThread) {
                FreeWhenSlotCard(
                    timeRange = state.slotContextMeta.ifBlank {
                        stringResource(R.string.calendar_slot_comments)
                    },
                    title = state.slotContextTitle.ifBlank { state.title },
                )
            }

            when {
                state.status is StatusState.Loading && state.comments.isEmpty() -> {
                    ThreadScreenShimmer(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                }
                state.comments.isEmpty() &&
                    state.proposals.isEmpty() &&
                    state.participants.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Size.dp4),
                        ) {
                            Text(
                                text = stringResource(R.string.calendar_thread_empty_title),
                                color = FreeWhenColors.Ink,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.calendar_thread_empty_subtitle),
                                color = FreeWhenColors.Ink.copy(alpha = 0.5f),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Size.dp8),
                    ) {
                        if (state.proposals.isNotEmpty()) {
                            item {
                                FreeWhenSectionLabel(
                                    text = stringResource(R.string.calendar_proposals),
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
                                FreeWhenSectionLabel(
                                    text = stringResource(R.string.calendar_participants),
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
                        item { Spacer(modifier = Modifier.height(Size.dp4)) }
                    }
                }
            }

            if (state.canJoin) {
                FreeWhenPrimaryButton(
                    label = stringResource(R.string.calendar_join_meeting),
                    onClick = handlers.onJoin,
                )
            } else if (state.joinedByMe) {
                FreeWhenMetaChip(text = stringResource(R.string.calendar_joined))
            }

            if (state.errorMessage.isNotBlank()) {
                Text(text = state.errorMessage, color = FreeWhenColors.Danger)
            }

            FreeWhenComposer(
                value = state.draft,
                onValueChange = handlers.onDraft,
                onSend = handlers.onSend,
                placeholder = stringResource(R.string.calendar_comment_hint),
            )
        }
    }
}

@Composable
private fun ProposalCard(
    proposal: ProposalUiModel,
    onConfirm: () -> Unit,
    onDecline: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Size.dp8)) {
        FreeWhenPersonRow(
            title = proposal.authorName,
            subtitle = proposal.body,
            trailing = {
                FreeWhenMetaChip(text = proposal.statusLabel)
            },
        )
        if (proposal.canConfirm || proposal.canDecline) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Size.dp8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (proposal.canConfirm) {
                    FreeWhenTextAction(
                        label = stringResource(R.string.calendar_confirm),
                        onClick = onConfirm,
                    )
                }
                if (proposal.canDecline) {
                    Text(
                        text = stringResource(R.string.calendar_decline),
                        color = FreeWhenColors.Danger,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable(onClick = onDecline)
                            .padding(horizontal = Size.dp12, vertical = Size.dp8),
                    )
                }
            }
        }
    }
}

@Composable
private fun ParticipantRow(participant: ParticipantUiModel) {
    val you = stringResource(R.string.calendar_you)
    FreeWhenPersonRow(
        title = if (participant.isMe) {
            "${participant.displayName} ($you)"
        } else {
            participant.displayName
        },
        subtitle = "",
        mutedAvatar = !participant.isMe,
    )
}

@Composable
private fun CommentBubble(comment: CommentUiModel) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Size.dp4),
        horizontalAlignment = if (comment.isMine) Alignment.End else Alignment.Start,
    ) {
        if (!comment.isMine) {
            Text(
                text = comment.authorName,
                color = FreeWhenColors.Ink.copy(alpha = 0.55f),
                fontWeight = FontWeight.SemiBold,
            )
        }
        FreeWhenMessageBubble(
            text = comment.body,
            outgoing = comment.isMine,
        )
        Text(
            text = comment.timeLabel,
            color = FreeWhenColors.Ink.copy(alpha = 0.45f),
        )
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
