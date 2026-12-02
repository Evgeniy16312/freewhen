package com.freewhen.feature.calendar.presentation.day

import androidx.compose.foundation.background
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.calendar.model.SlotVisibility
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.model.SlotUiModel
import com.freewhen.navigation.NavRoutes
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.components.FreeWhenTopBar
import com.freewhen.ui.designsystem.FreeWhenBackIconButton
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.mvi.ObserveAsEvents
import com.freewhen.ui.mvi.StatusState
import java.time.format.DateTimeFormatter

@Composable
fun DayScreen(
    viewModel: DayViewModel = hiltViewModel(),
) {
    val state = viewModel.viewState
    val navigator = LocalNavigator.current

    ObserveAsEvents(viewModel.effect) { effect ->
        when (effect) {
            DayEffect.NavigateBack -> navigator.navigateUp()
            is DayEffect.OpenDayThread ->
                navigator.navigate(
                    NavRoutes.threadDay(effect.date.format(DateTimeFormatter.ISO_LOCAL_DATE)),
                )
            is DayEffect.OpenSlotThread ->
                navigator.navigate(NavRoutes.threadSlot(effect.slotId))
        }
    }

    val handlers = remember(viewModel) {
        DayHandlers(
            onBack = { viewModel.onIntent(DayIntent.OnBack) },
            onNoteChanged = { viewModel.onIntent(DayIntent.OnNoteChanged(it)) },
            onSaveNote = { viewModel.onIntent(DayIntent.OnSaveNote) },
            onAddSlot = { viewModel.onIntent(DayIntent.OnAddSlotClick) },
            onDismissSheet = { viewModel.onIntent(DayIntent.OnDismissSheet) },
            onOccupancy = { viewModel.onIntent(DayIntent.OnDraftOccupancy(it)) },
            onVisibility = { viewModel.onIntent(DayIntent.OnDraftVisibility(it)) },
            onStartHour = { viewModel.onIntent(DayIntent.OnDraftStartHour(it)) },
            onStartMinute = { viewModel.onIntent(DayIntent.OnDraftStartMinute(it)) },
            onEndHour = { viewModel.onIntent(DayIntent.OnDraftEndHour(it)) },
            onEndMinute = { viewModel.onIntent(DayIntent.OnDraftEndMinute(it)) },
            onTitle = { viewModel.onIntent(DayIntent.OnDraftTitle(it)) },
            onDraftNote = { viewModel.onIntent(DayIntent.OnDraftNote(it)) },
            onSaveSlot = { viewModel.onIntent(DayIntent.OnSaveSlot) },
            onDelete = { viewModel.onIntent(DayIntent.OnDeleteSlot(it)) },
            onOpenSlotThread = { id, canComment ->
                viewModel.onIntent(DayIntent.OnOpenSlotThread(id, canComment))
            },
            onOpenDayThread = { viewModel.onIntent(DayIntent.OnOpenDayThread) },
        )
    }

    DayContent(state = state, handlers = handlers)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayContent(
    state: DayState,
    handlers: DayHandlers,
) {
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
                .padding(Size.dp16)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Size.dp12),
        ) {
            if (state.isViewer && !state.friendName.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.calendar_friend_day_subtitle, state.friendName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FreeWhenColors.Olive,
                )
            }

            Text(
                text = state.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Ink,
            )

            if (state.isViewer) {
                if (state.dayNote.isNotBlank()) {
                    Text(
                        text = state.dayNote,
                        color = FreeWhenColors.Ink.copy(alpha = 0.8f),
                    )
                }
            } else {
                OutlinedTextField(
                    value = state.dayNote,
                    onValueChange = handlers.onNoteChanged,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.calendar_day_note_hint)) },
                    colors = fieldColors(),
                )
                TextButton(onClick = handlers.onSaveNote) {
                    Text(stringResource(R.string.calendar_save), color = FreeWhenColors.Olive)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.calendar_slots),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FreeWhenColors.Ink,
                )
                if (!state.isViewer) {
                    Button(
                        onClick = handlers.onAddSlot,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FreeWhenColors.Olive,
                            contentColor = FreeWhenColors.OnOlive,
                        ),
                    ) {
                        Text(stringResource(R.string.calendar_add_slot))
                    }
                }
            }

            if (state.status is StatusState.Loading && state.slots.isEmpty()) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = FreeWhenColors.Olive,
                )
            }

            if (state.slots.isEmpty() && state.status is StatusState.Success) {
                Text(
                    text = stringResource(R.string.calendar_empty_day),
                    color = FreeWhenColors.Ink.copy(alpha = 0.6f),
                )
            }

            state.slots.forEach { slot ->
                SlotCard(
                    slot = slot,
                    isViewer = state.isViewer,
                    onComment = { handlers.onOpenSlotThread(slot.id, slot.canComment) },
                    onDelete = { handlers.onDelete(slot.id) },
                    onOpenThread = { handlers.onOpenSlotThread(slot.id, true) },
                )
            }

            if (!state.isViewer || state.grant == FriendGrant.FULL) {
                OutlinedButton(
                    onClick = handlers.onOpenDayThread,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "${stringResource(R.string.calendar_day_comments)} (${state.dayCommentCount})",
                        color = FreeWhenColors.Ink,
                    )
                }
            }

            if (state.errorMessage.isNotBlank()) {
                Text(text = state.errorMessage, color = FreeWhenColors.Danger)
            }
        }
    }

    if (state.showCreateSheet && !state.isViewer) {
        ModalBottomSheet(
            onDismissRequest = handlers.onDismissSheet,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = FreeWhenColors.Surface,
        ) {
            CreateSlotSheet(state = state, handlers = handlers)
        }
    }
}

@Composable
private fun SlotCard(
    slot: SlotUiModel,
    isViewer: Boolean,
    onComment: () -> Unit,
    onDelete: () -> Unit,
    onOpenThread: () -> Unit,
) {
    val bg = when {
        slot.isMeeting -> FreeWhenColors.Olive.copy(alpha = 0.22f)
        slot.isFree -> FreeWhenColors.OliveMuted
        else -> FreeWhenColors.Busy
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Size.dp12))
            .background(bg)
            .padding(Size.dp12),
        verticalArrangement = Arrangement.spacedBy(Size.dp4),
    ) {
        Text(
            text = slot.timeRange,
            style = MaterialTheme.typography.labelLarge,
            color = FreeWhenColors.Ink.copy(alpha = 0.7f),
        )
        Text(
            text = slot.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = FreeWhenColors.Ink,
        )
        if (slot.note.isNotBlank()) {
            Text(text = slot.note, color = FreeWhenColors.Ink.copy(alpha = 0.75f))
        }
        if (slot.proposalStatusLabel.isNotBlank()) {
            Text(
                text = slot.proposalStatusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = FreeWhenColors.Olive,
            )
        }
        if (slot.isMeeting && slot.participantCount > 0) {
            Text(
                text = stringResource(R.string.calendar_participants_count, slot.participantCount),
                style = MaterialTheme.typography.labelSmall,
                color = FreeWhenColors.Ink.copy(alpha = 0.65f),
            )
        }
        if (!isViewer && slot.visibilityLabel.isNotBlank()) {
            Text(
                text = slot.visibilityLabel,
                style = MaterialTheme.typography.labelSmall,
                color = FreeWhenColors.Ink.copy(alpha = 0.55f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (slot.canComment) {
                TextButton(onClick = onComment) {
                    Text(
                        text = "${stringResource(R.string.calendar_comment_slot)} (${slot.commentCount})",
                        color = FreeWhenColors.Olive,
                    )
                }
            } else if (slot.isMeeting || slot.proposalStatusLabel.isNotBlank()) {
                TextButton(onClick = onOpenThread) {
                    Text(
                        text = stringResource(R.string.calendar_open_thread),
                        color = FreeWhenColors.Olive,
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.calendar_comments_hidden),
                    color = FreeWhenColors.Ink.copy(alpha = 0.45f),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(vertical = Size.dp12),
                )
            }
            if (!isViewer) {
                TextButton(onClick = onDelete) {
                    Text(stringResource(R.string.calendar_delete), color = FreeWhenColors.Danger)
                }
            }
        }
        if (slot.canJoin) {
            Button(
                onClick = onOpenThread,
                colors = ButtonDefaults.buttonColors(
                    containerColor = FreeWhenColors.Olive,
                    contentColor = FreeWhenColors.OnOlive,
                ),
            ) {
                Text(stringResource(R.string.calendar_join_meeting))
            }
        } else if (slot.joinedByMe) {
            Text(
                text = stringResource(R.string.calendar_joined),
                color = FreeWhenColors.Olive,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun CreateSlotSheet(
    state: DayState,
    handlers: DayHandlers,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Size.dp16),
        verticalArrangement = Arrangement.spacedBy(Size.dp12),
    ) {
        Text(
            text = stringResource(R.string.calendar_new_slot),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = FreeWhenColors.Ink,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Size.dp8)) {
            OccupancyChip(
                label = stringResource(R.string.calendar_free),
                selected = state.draftOccupancy == EventOccupancy.FREE,
                onClick = { handlers.onOccupancy(EventOccupancy.FREE) },
            )
            OccupancyChip(
                label = stringResource(R.string.calendar_busy),
                selected = state.draftOccupancy == EventOccupancy.BUSY,
                onClick = { handlers.onOccupancy(EventOccupancy.BUSY) },
            )
        }
        Text(
            text = stringResource(R.string.calendar_visibility),
            style = MaterialTheme.typography.labelLarge,
            color = FreeWhenColors.Ink,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Size.dp8)) {
            OccupancyChip(
                label = stringResource(R.string.calendar_visibility_friends),
                selected = state.draftVisibility == SlotVisibility.FRIENDS,
                onClick = { handlers.onVisibility(SlotVisibility.FRIENDS) },
            )
            OccupancyChip(
                label = stringResource(R.string.calendar_visibility_free_busy),
                selected = state.draftVisibility == SlotVisibility.FREE_BUSY,
                onClick = { handlers.onVisibility(SlotVisibility.FREE_BUSY) },
            )
            OccupancyChip(
                label = stringResource(R.string.calendar_visibility_private),
                selected = state.draftVisibility == SlotVisibility.PRIVATE,
                onClick = { handlers.onVisibility(SlotVisibility.PRIVATE) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Size.dp8)) {
            OutlinedTextField(
                value = state.draftStartHour,
                onValueChange = handlers.onStartHour,
                modifier = Modifier.weight(1f),
                label = { Text(stringResource(R.string.calendar_start)) },
                colors = fieldColors(),
            )
            OutlinedTextField(
                value = state.draftStartMinute,
                onValueChange = handlers.onStartMinute,
                modifier = Modifier.weight(1f),
                label = { Text(stringResource(R.string.calendar_start_minute)) },
                colors = fieldColors(),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Size.dp8)) {
            OutlinedTextField(
                value = state.draftEndHour,
                onValueChange = handlers.onEndHour,
                modifier = Modifier.weight(1f),
                label = { Text(stringResource(R.string.calendar_end)) },
                colors = fieldColors(),
            )
            OutlinedTextField(
                value = state.draftEndMinute,
                onValueChange = handlers.onEndMinute,
                modifier = Modifier.weight(1f),
                label = { Text(stringResource(R.string.calendar_end_minute)) },
                colors = fieldColors(),
            )
        }
        OutlinedTextField(
            value = state.draftTitle,
            onValueChange = handlers.onTitle,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.calendar_title_label)) },
            colors = fieldColors(),
        )
        OutlinedTextField(
            value = state.draftNote,
            onValueChange = handlers.onDraftNote,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.calendar_note_label)) },
            colors = fieldColors(),
        )
        Button(
            onClick = handlers.onSaveSlot,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = FreeWhenColors.Olive,
                contentColor = FreeWhenColors.OnOlive,
            ),
        ) {
            Text(stringResource(R.string.calendar_save))
        }
        TextButton(
            onClick = handlers.onDismissSheet,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(stringResource(R.string.calendar_cancel), color = FreeWhenColors.Ink)
        }
        Spacer(modifier = Modifier.height(Size.dp16))
    }
}

@Composable
private fun OccupancyChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) FreeWhenColors.Olive else FreeWhenColors.Surface
    val fg = if (selected) FreeWhenColors.OnOlive else FreeWhenColors.Ink
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = fg),
    ) {
        Text(label)
    }
}

@Composable
private fun fieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = FreeWhenColors.Olive,
        unfocusedBorderColor = FreeWhenColors.Line,
        focusedLabelColor = FreeWhenColors.Olive,
        cursorColor = FreeWhenColors.Olive,
        focusedTextColor = FreeWhenColors.Ink,
        unfocusedTextColor = FreeWhenColors.Ink,
    )

private data class DayHandlers(
    val onBack: () -> Unit,
    val onNoteChanged: (String) -> Unit,
    val onSaveNote: () -> Unit,
    val onAddSlot: () -> Unit,
    val onDismissSheet: () -> Unit,
    val onOccupancy: (EventOccupancy) -> Unit,
    val onVisibility: (SlotVisibility) -> Unit,
    val onStartHour: (String) -> Unit,
    val onStartMinute: (String) -> Unit,
    val onEndHour: (String) -> Unit,
    val onEndMinute: (String) -> Unit,
    val onTitle: (String) -> Unit,
    val onDraftNote: (String) -> Unit,
    val onSaveSlot: () -> Unit,
    val onDelete: (String) -> Unit,
    val onOpenSlotThread: (String, Boolean) -> Unit,
    val onOpenDayThread: () -> Unit,
)
