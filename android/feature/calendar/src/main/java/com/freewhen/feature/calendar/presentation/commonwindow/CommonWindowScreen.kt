package com.freewhen.feature.calendar.presentation.commonwindow

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.feature.calendar.R
import com.freewhen.navigation.NavRoutes
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.designsystem.FreeWhenErrorSnackbar
import com.freewhen.ui.designsystem.FreeWhenNavHeader
import com.freewhen.ui.designsystem.FreeWhenOutlinedField
import com.freewhen.ui.designsystem.FreeWhenPrimaryButton
import com.freewhen.ui.designsystem.FreeWhenSearchField
import com.freewhen.ui.designsystem.FreeWhenSelectableRow
import com.freewhen.ui.designsystem.FreeWhenShape
import com.freewhen.ui.mvi.ObserveAsEvents
import com.freewhen.ui.mvi.StatusState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommonWindowScreen(
    viewModel: CommonWindowViewModel = hiltViewModel(),
) {
    val state = viewModel.viewState
    val navigator = LocalNavigator.current

    ObserveAsEvents(viewModel.effect) { effect ->
        when (effect) {
            CommonWindowEffect.NavigateBack -> navigator.navigateUp()
            is CommonWindowEffect.OpenThread ->
                navigator.navigate(NavRoutes.threadSlot(effect.slotId))
            CommonWindowEffect.OpenFeed -> navigator.navigateUp()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            FreeWhenNavHeader(
                title = when (state.step) {
                    CommonWindowStep.Picker -> stringResource(R.string.common_window_picker_title)
                    CommonWindowStep.Results -> stringResource(R.string.common_window_results_title)
                    CommonWindowStep.Done -> stringResource(R.string.common_window_done_title)
                },
                onBack = { viewModel.onIntent(CommonWindowIntent.OnBack) },
            )

            when (state.step) {
                CommonWindowStep.Picker -> PickerStep(
                    state = state,
                    onQuery = { viewModel.onIntent(CommonWindowIntent.OnQueryChanged(it)) },
                    onToggle = { viewModel.onIntent(CommonWindowIntent.OnToggleFriend(it)) },
                    onFind = { viewModel.onIntent(CommonWindowIntent.OnFindClick) },
                )
                CommonWindowStep.Results -> ResultsStep(
                    state = state,
                    onSelect = { viewModel.onIntent(CommonWindowIntent.OnSelectWindow(it)) },
                    onPropose = { viewModel.onIntent(CommonWindowIntent.OnProposeClick) },
                )
                CommonWindowStep.Done -> DoneStep(
                    summary = state.doneSummary,
                    onOpenThread = { viewModel.onIntent(CommonWindowIntent.OnOpenThread) },
                    onFeed = { viewModel.onIntent(CommonWindowIntent.OnDoneToFeed) },
                )
            }
        }
        FreeWhenErrorSnackbar(
            message = state.errorMessage,
            epoch = state.errorEpoch,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = Size.dp16),
        )
    }

    if (state.showProposeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.onIntent(CommonWindowIntent.OnProposeDismiss) },
            sheetState = sheetState,
            containerColor = FreeWhenColors.Surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Size.dp16)
                    .padding(bottom = Size.dp24),
                verticalArrangement = Arrangement.spacedBy(Size.dp12),
            ) {
                Text(
                    text = stringResource(R.string.common_window_propose_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FreeWhenColors.Ink,
                )
                state.selectedWindow?.let { slot ->
                    Text(
                        text = slot.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FreeWhenColors.Ink.copy(alpha = 0.7f),
                    )
                }
                FreeWhenOutlinedField(
                    value = state.proposeBody,
                    onValueChange = { viewModel.onIntent(CommonWindowIntent.OnProposeBodyChanged(it)) },
                    label = stringResource(R.string.common_window_propose_hint),
                    singleLine = false,
                    modifier = Modifier.height(96.dp),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Size.dp8),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = { viewModel.onIntent(CommonWindowIntent.OnProposeDismiss) },
                        modifier = Modifier.weight(1f),
                        shape = FreeWhenShape.Card,
                    ) {
                        Text(stringResource(R.string.calendar_cancel))
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        FreeWhenPrimaryButton(
                            label = stringResource(R.string.common_window_send),
                            onClick = { viewModel.onIntent(CommonWindowIntent.OnProposeConfirm) },
                            loading = state.proposing,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerStep(
    state: CommonWindowState,
    onQuery: (String) -> Unit,
    onToggle: (String) -> Unit,
    onFind: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Size.dp16),
    ) {
        Text(
            text = stringResource(R.string.common_window_picker_sub),
            style = MaterialTheme.typography.bodySmall,
            color = FreeWhenColors.Ink.copy(alpha = 0.55f),
            modifier = Modifier.padding(bottom = Size.dp10),
        )
        FreeWhenSearchField(
            query = state.query,
            onQueryChange = onQuery,
            placeholder = stringResource(R.string.friends_search_placeholder),
            modifier = Modifier.padding(bottom = Size.dp12),
        )
        if (state.friends.isEmpty() && state.status !is StatusState.Loading) {
            Text(
                text = stringResource(R.string.common_window_no_friends),
                color = FreeWhenColors.Ink.copy(alpha = 0.65f),
                modifier = Modifier
                    .weight(1f)
                    .padding(top = Size.dp8),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Size.dp8),
                contentPadding = PaddingValues(bottom = Size.dp12),
            ) {
                items(state.filteredFriends, key = { it.id }) { friend ->
                    FreeWhenSelectableRow(
                        title = friend.name,
                        subtitle = friend.todayHint,
                        selected = friend.selected,
                        onClick = { onToggle(friend.id) },
                    )
                }
            }
        }
        FreeWhenPrimaryButton(
            label = stringResource(R.string.common_window_find, state.selectedCount),
            onClick = onFind,
            enabled = state.selectedCount > 0,
            loading = state.status is StatusState.Loading,
            modifier = Modifier.padding(vertical = Size.dp12),
        )
    }
}

@Composable
private fun ResultsStep(
    state: CommonWindowState,
    onSelect: (Int) -> Unit,
    onPropose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Size.dp16),
    ) {
        Text(
            text = stringResource(
                R.string.common_window_results_sub,
                state.selectedCount,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = FreeWhenColors.Ink.copy(alpha = 0.55f),
            modifier = Modifier.padding(bottom = Size.dp12),
        )
        if (state.windows.isEmpty()) {
            Text(
                text = stringResource(R.string.common_window_empty),
                color = FreeWhenColors.Ink.copy(alpha = 0.7f),
                modifier = Modifier
                    .weight(1f)
                    .padding(top = Size.dp24),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Size.dp10),
                contentPadding = PaddingValues(bottom = Size.dp12),
            ) {
                itemsIndexed(state.windows) { index, slot ->
                    WindowCard(
                        slot = slot,
                        onClick = { onSelect(index) },
                    )
                }
            }
        }
        FreeWhenPrimaryButton(
            label = stringResource(R.string.common_window_propose),
            onClick = onPropose,
            enabled = state.windows.isNotEmpty(),
            modifier = Modifier.padding(vertical = Size.dp12),
        )
    }
}

@Composable
private fun WindowCard(
    slot: CommonWindowSlotUi,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FreeWhenShape.Card)
            .background(
                if (slot.selected) FreeWhenColors.OliveMuted
                else FreeWhenColors.Ink.copy(alpha = 0.03f),
            )
            .then(
                if (slot.selected) {
                    Modifier.border(
                        width = Size.dp2,
                        color = FreeWhenColors.Olive,
                        shape = FreeWhenShape.Card,
                    )
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(Size.dp14),
    ) {
        Text(
            text = slot.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = FreeWhenColors.Ink,
        )
        Spacer(modifier = Modifier.height(Size.dp4))
        Text(
            text = slot.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = FreeWhenColors.Ink.copy(alpha = 0.55f),
        )
    }
}

@Composable
private fun DoneStep(
    summary: String,
    onOpenThread: () -> Unit,
    onFeed: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Size.dp16),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.common_window_done_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = FreeWhenColors.Ink,
        )
        Spacer(modifier = Modifier.height(Size.dp8))
        Text(
            text = summary,
            style = MaterialTheme.typography.bodyMedium,
            color = FreeWhenColors.Ink.copy(alpha = 0.65f),
        )
        Spacer(modifier = Modifier.height(Size.dp24))
        FreeWhenPrimaryButton(
            label = stringResource(R.string.common_window_open_slot),
            onClick = onOpenThread,
        )
        Spacer(modifier = Modifier.height(Size.dp8))
        TextButton(onClick = onFeed) {
            Text(
                text = stringResource(R.string.common_window_to_feed),
                color = FreeWhenColors.Olive,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
