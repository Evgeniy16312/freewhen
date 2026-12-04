package com.freewhen.feature.calendar.presentation.day

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.calendar.model.SlotVisibility
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.model.SlotUiModel
import com.freewhen.navigation.NavRoutes
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.designsystem.AtmosphereBackground
import com.freewhen.ui.designsystem.DayScreenShimmer
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.designsystem.FreeWhenCommentsEntryRow
import com.freewhen.ui.designsystem.FreeWhenDayNoteCard
import com.freewhen.ui.designsystem.FreeWhenEmptySlotsCard
import com.freewhen.ui.designsystem.FreeWhenIconAction
import com.freewhen.ui.designsystem.FreeWhenMetaChip
import com.freewhen.ui.designsystem.FreeWhenOutlinedField
import com.freewhen.ui.designsystem.FreeWhenPrimaryButton
import com.freewhen.ui.designsystem.FreeWhenSectionLabel
import com.freewhen.ui.designsystem.FreeWhenSegmentOption
import com.freewhen.ui.designsystem.FreeWhenSegmentedControl
import com.freewhen.ui.designsystem.FreeWhenSelectableRow
import com.freewhen.ui.designsystem.FreeWhenSlotCard
import com.freewhen.ui.designsystem.FreeWhenSlotTone
import com.freewhen.ui.designsystem.FreeWhenTextAction
import com.freewhen.ui.designsystem.FreeWhenTimelineDot
import com.freewhen.ui.designsystem.FreeWhenTimelineRail
import com.freewhen.ui.designsystem.FreeWhenTimelineTimeRow
import com.freewhen.ui.designsystem.FreeWhenTimelineTone
import com.freewhen.ui.designsystem.FreeWhenTopBar
import com.freewhen.ui.mvi.ObserveAsEvents
import com.freewhen.ui.mvi.StatusState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun DayScreen(
    viewModel: DayViewModel = hiltViewModel(),
) {
    val state = viewModel.viewState
    val navigator = LocalNavigator.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onIntent(DayIntent.OnResumeRefresh)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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
            onEditSlot = { viewModel.onIntent(DayIntent.OnEditSlot(it)) },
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
            onRefresh = { viewModel.onIntent(DayIntent.OnRefresh) },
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
    val locale = remember { Locale("ru") }
    val heroDate = remember(state.date, locale) {
        state.date.format(DateTimeFormatter.ofPattern("d MMMM", locale))
    }
    val weekday = remember(state.date, locale) {
        state.date.dayOfWeek
            .getDisplayName(TextStyle.FULL, locale)
            .lowercase(locale)
    }
    val heroSubtitleText = if (state.date == LocalDate.now()) {
        stringResource(R.string.calendar_day_hero_today, weekday)
    } else {
        weekday
    }

    FreeWhenScaffold(
        containerColor = Color.Transparent,
        errorMessage = if (!state.showCreateSheet) state.errorMessage else "",
        errorEpoch = state.errorEpoch,
        topBar = {
            FreeWhenTopBar(
                title = stringResource(R.string.calendar_day_screen_title),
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
                actions = {
                    if (!state.isViewer) {
                        FreeWhenIconAction(
                            onClick = handlers.onAddSlot,
                            contentDescription = stringResource(R.string.calendar_add_slot_cd),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = FreeWhenColors.Ink,
                            )
                        }
                    }
                },
            )
        },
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
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = Size.dp16)
                    .padding(top = Size.dp8, bottom = Size.dp16),
                verticalArrangement = Arrangement.spacedBy(Size.dp12),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Size.dp12),
                ) {
                    Text(
                        text = heroDate,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = FreeWhenColors.Ink,
                    )
                    Text(
                        text = heroSubtitleText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FreeWhenColors.Ink.copy(alpha = 0.5f),
                    )

                    if (state.isViewer && !state.friendName.isNullOrBlank()) {
                        FreeWhenMetaChip(
                            text = stringResource(
                                R.string.calendar_friend_day_subtitle,
                                state.friendName,
                            ),
                        )
                    }

                    if (state.isViewer) {
                        if (state.dayNote.isNotBlank()) {
                            FreeWhenDayNoteCard(
                                value = state.dayNote,
                                onValueChange = {},
                                placeholder = stringResource(R.string.calendar_day_note_hint),
                                label = stringResource(R.string.calendar_day_note_label),
                                readOnly = true,
                            )
                        }
                    } else {
                        FreeWhenDayNoteCard(
                            value = state.dayNote,
                            onValueChange = handlers.onNoteChanged,
                            placeholder = stringResource(R.string.calendar_day_note_hint),
                            label = stringResource(R.string.calendar_day_note_label),
                            saveLabel = stringResource(R.string.calendar_save),
                            onSave = handlers.onSaveNote,
                            onFocusLost = handlers.onSaveNote,
                        )
                    }

                    FreeWhenSectionLabel(text = stringResource(R.string.calendar_slots))

                    if (state.status is StatusState.Loading && state.slots.isEmpty()) {
                        DayScreenShimmer()
                    } else if (state.slots.isEmpty() && state.status is StatusState.Success) {
                        FreeWhenEmptySlotsCard(
                            title = stringResource(R.string.calendar_empty_day_title),
                            subtitle = if (state.isViewer) {
                                stringResource(R.string.calendar_empty_day_viewer)
                            } else {
                                stringResource(R.string.calendar_empty_day_subtitle)
                            },
                            actionLabel = if (!state.isViewer) {
                                stringResource(R.string.calendar_add_slot_cta)
                            } else {
                                null
                            },
                            onAction = if (!state.isViewer) handlers.onAddSlot else null,
                        )
                    } else {
                        state.slots.forEachIndexed { index, slot ->
                            SlotRow(
                                slot = slot,
                                isViewer = state.isViewer,
                                showRail = index < state.slots.lastIndex,
                                onComment = {
                                    handlers.onOpenSlotThread(slot.id, slot.canComment)
                                },
                                onEdit = { handlers.onEditSlot(slot) },
                                onDelete = { handlers.onDelete(slot.id) },
                                onOpenThread = {
                                    handlers.onOpenSlotThread(slot.id, true)
                                },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(Size.dp8))
                }

                if (!state.isViewer || state.grant == FriendGrant.FULL) {
                    FreeWhenCommentsEntryRow(
                        label = stringResource(R.string.calendar_day_comments),
                        count = state.dayCommentCount,
                        onClick = handlers.onOpenDayThread,
                    )
                }
            }
        }
    }

    if (state.showCreateSheet && !state.isViewer) {
        CreateSlotFullScreen(
            state = state,
            handlers = handlers,
        )
    }
}

@Composable
private fun SlotRow(
    slot: SlotUiModel,
    isViewer: Boolean,
    showRail: Boolean,
    onComment: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenThread: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Size.dp10),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = Size.dp16),
        ) {
            FreeWhenTimelineDot(
                tone = if (slot.isFree || slot.isMeeting) {
                    FreeWhenTimelineTone.Start
                } else {
                    FreeWhenTimelineTone.End
                },
            )
            if (showRail) {
                FreeWhenTimelineRail(
                    modifier = Modifier.height(Size.dp48),
                )
            }
        }
        FreeWhenSlotCard(
            timeRange = slot.timeRange,
            title = slot.title,
            note = slot.note.takeIf { it.isNotBlank() },
            tone = when {
                slot.isMeeting -> FreeWhenSlotTone.Meeting
                slot.isFree -> FreeWhenSlotTone.Free
                else -> FreeWhenSlotTone.Busy
            },
            modifier = Modifier.weight(1f),
            footer = {
                SlotCardFooter(
                    slot = slot,
                    isViewer = isViewer,
                    onComment = onComment,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    onOpenThread = onOpenThread,
                )
            },
        )
    }
}

@Composable
private fun SlotCardFooter(
    slot: SlotUiModel,
    isViewer: Boolean,
    onComment: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenThread: () -> Unit,
) {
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
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (slot.canComment) {
            FreeWhenTextAction(
                label = stringResource(
                    R.string.calendar_comment_slot_count,
                    slot.commentCount,
                ),
                onClick = onComment,
            )
        } else if (slot.isMeeting || slot.proposalStatusLabel.isNotBlank()) {
            FreeWhenTextAction(
                label = stringResource(R.string.calendar_open_thread),
                onClick = onOpenThread,
            )
        } else {
            Text(
                text = stringResource(R.string.calendar_comments_hidden),
                color = FreeWhenColors.Ink.copy(alpha = 0.45f),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(vertical = Size.dp12),
            )
        }
        if (!isViewer) {
            Row(horizontalArrangement = Arrangement.spacedBy(Size.dp4)) {
                TextButton(onClick = onEdit) {
                    Text(stringResource(R.string.calendar_edit), color = FreeWhenColors.Olive)
                }
                TextButton(onClick = onDelete) {
                    Text(stringResource(R.string.calendar_delete), color = FreeWhenColors.Danger)
                }
            }
        }
    }
    if (slot.canJoin) {
        FreeWhenPrimaryButton(
            label = stringResource(R.string.calendar_join_meeting),
            onClick = onOpenThread,
        )
    } else if (slot.joinedByMe) {
        Text(
            text = stringResource(R.string.calendar_joined),
            color = FreeWhenColors.Olive,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/**
 * Style B · 03: full-screen create form (not a bottom sheet).
 * Sticky «Сохранить» stays above the keyboard; no swipe-dismiss.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateSlotFullScreen(
    state: DayState,
    handlers: DayHandlers,
) {
    BackHandler(onBack = handlers.onDismissSheet)
    var picking by remember { mutableStateOf<TimePickTarget?>(null) }
    val durationText = formatDuration(
        startHour = state.draftStartHour.toIntOrNull() ?: 0,
        startMinute = state.draftStartMinute.toIntOrNull() ?: 0,
        endHour = state.draftEndHour.toIntOrNull() ?: 0,
        endMinute = state.draftEndMinute.toIntOrNull() ?: 0,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(2f),
    ) {
        AtmosphereBackground()
        FreeWhenScaffold(
            containerColor = Color.Transparent,
            errorMessage = state.errorMessage,
            errorEpoch = state.errorEpoch,
            topBar = {
                FreeWhenTopBar(
                    title = stringResource(
                        if (state.isEditing) {
                            R.string.calendar_edit_slot
                        } else {
                            R.string.calendar_new_slot
                        },
                    ),
                    navigationIcon = {
                        FreeWhenIconAction(
                            onClick = handlers.onDismissSheet,
                            contentDescription = stringResource(R.string.calendar_cancel),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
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
                    .navigationBarsPadding(),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Size.dp16)
                        .padding(top = Size.dp8, bottom = Size.dp16),
                    verticalArrangement = Arrangement.spacedBy(Size.dp14),
                ) {
                    if (state.draftOccupancy != EventOccupancy.MEETING) {
                        FreeWhenSegmentedControl(
                            options = listOf(
                                FreeWhenSegmentOption(
                                    value = EventOccupancy.FREE,
                                    label = stringResource(R.string.calendar_free),
                                ),
                                FreeWhenSegmentOption(
                                    value = EventOccupancy.BUSY,
                                    label = stringResource(R.string.calendar_busy),
                                    selectedColor = FreeWhenColors.BusyAccent,
                                ),
                            ),
                            selected = state.draftOccupancy,
                            onSelect = handlers.onOccupancy,
                        )
                    } else {
                        FreeWhenMetaChip(text = stringResource(R.string.calendar_meeting))
                    }

                    if (durationText != null) {
                        FreeWhenMetaChip(text = durationText)
                    }

                    FreeWhenTimelineTimeRow(
                        label = stringResource(R.string.calendar_start_label),
                        time = formatHm(state.draftStartHour, state.draftStartMinute),
                        tone = FreeWhenTimelineTone.Start,
                        onClick = { picking = TimePickTarget.Start },
                        trailing = stringResource(R.string.calendar_today_short),
                    )
                    FreeWhenTimelineRail()
                    FreeWhenTimelineTimeRow(
                        label = stringResource(R.string.calendar_end_label),
                        time = formatHm(state.draftEndHour, state.draftEndMinute),
                        tone = FreeWhenTimelineTone.End,
                        onClick = { picking = TimePickTarget.End },
                        trailing = stringResource(R.string.calendar_today_short),
                    )

                    FreeWhenOutlinedField(
                        value = state.draftTitle,
                        onValueChange = handlers.onTitle,
                        label = stringResource(R.string.calendar_title_label),
                    )
                    FreeWhenOutlinedField(
                        value = state.draftNote,
                        onValueChange = handlers.onDraftNote,
                        label = stringResource(R.string.calendar_note_label),
                        singleLine = false,
                    )

                    FreeWhenSectionLabel(text = stringResource(R.string.calendar_visibility))
                    FreeWhenSelectableRow(
                        title = stringResource(R.string.calendar_visibility_friends),
                        subtitle = stringResource(R.string.calendar_visibility_hint_friends),
                        selected = state.draftVisibility == SlotVisibility.FRIENDS,
                        onClick = { handlers.onVisibility(SlotVisibility.FRIENDS) },
                    )
                    FreeWhenSelectableRow(
                        title = stringResource(R.string.calendar_visibility_free_busy),
                        subtitle = stringResource(R.string.calendar_visibility_hint_free_busy),
                        selected = state.draftVisibility == SlotVisibility.FREE_BUSY,
                        onClick = { handlers.onVisibility(SlotVisibility.FREE_BUSY) },
                    )
                    FreeWhenSelectableRow(
                        title = stringResource(R.string.calendar_visibility_private),
                        subtitle = stringResource(R.string.calendar_visibility_hint_private),
                        selected = state.draftVisibility == SlotVisibility.PRIVATE,
                        onClick = { handlers.onVisibility(SlotVisibility.PRIVATE) },
                    )
                }

                FreeWhenPrimaryButton(
                    label = stringResource(R.string.calendar_save),
                    onClick = handlers.onSaveSlot,
                    modifier = Modifier
                        .padding(horizontal = Size.dp16)
                        .padding(bottom = Size.dp16),
                )
            }
        }
    }

    picking?.let { target ->
        val hour = when (target) {
            TimePickTarget.Start -> state.draftStartHour.toIntOrNull() ?: 19
            TimePickTarget.End -> state.draftEndHour.toIntOrNull() ?: 21
        }.coerceIn(0, 23)
        val minute = when (target) {
            TimePickTarget.Start -> state.draftStartMinute.toIntOrNull() ?: 0
            TimePickTarget.End -> state.draftEndMinute.toIntOrNull() ?: 0
        }.coerceIn(0, 59)
        val pickerState = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { picking = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val h = pickerState.hour.toString().padStart(2, '0')
                        val m = pickerState.minute.toString().padStart(2, '0')
                        when (target) {
                            TimePickTarget.Start -> {
                                handlers.onStartHour(h)
                                handlers.onStartMinute(m)
                            }
                            TimePickTarget.End -> {
                                handlers.onEndHour(h)
                                handlers.onEndMinute(m)
                            }
                        }
                        picking = null
                    },
                ) {
                    Text(stringResource(R.string.calendar_done), color = FreeWhenColors.Olive)
                }
            },
            dismissButton = {
                TextButton(onClick = { picking = null }) {
                    Text(stringResource(R.string.calendar_cancel), color = FreeWhenColors.Ink)
                }
            },
            title = {
                Text(
                    text = stringResource(R.string.calendar_pick_time),
                    color = FreeWhenColors.Ink,
                )
            },
            text = { TimePicker(state = pickerState) },
            containerColor = FreeWhenColors.Surface,
        )
    }
}

private enum class TimePickTarget { Start, End }

private fun formatHm(
    hour: String,
    minute: String,
): String {
    val h = (hour.toIntOrNull() ?: 0).coerceIn(0, 23)
    val m = (minute.toIntOrNull() ?: 0).coerceIn(0, 59)
    return "%02d:%02d".format(h, m)
}

@Composable
private fun formatDuration(
    startHour: Int,
    startMinute: Int,
    endHour: Int,
    endMinute: Int,
): String? {
    val minutes = (endHour * 60 + endMinute) - (startHour * 60 + startMinute)
    if (minutes <= 0) return null
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> stringResource(R.string.calendar_duration_hours_minutes, h, m)
        h > 0 -> stringResource(R.string.calendar_duration_hours, h)
        else -> stringResource(R.string.calendar_duration_minutes, m)
    }
}

private data class DayHandlers(
    val onBack: () -> Unit,
    val onNoteChanged: (String) -> Unit,
    val onSaveNote: () -> Unit,
    val onAddSlot: () -> Unit,
    val onEditSlot: (SlotUiModel) -> Unit,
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
    val onRefresh: () -> Unit,
)
