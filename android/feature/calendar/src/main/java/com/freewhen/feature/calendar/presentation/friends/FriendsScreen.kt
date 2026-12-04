package com.freewhen.feature.calendar.presentation.friends

import android.Manifest
import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.core.app.ActivityCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.feature.calendar.R
import com.freewhen.navigation.NavRoutes
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.designsystem.FreeWhenCompactChip
import com.freewhen.ui.designsystem.FreeWhenPersonRow
import com.freewhen.ui.designsystem.FreeWhenSearchField
import com.freewhen.ui.designsystem.FreeWhenSectionLabel
import com.freewhen.ui.designsystem.FreeWhenShape
import com.freewhen.ui.designsystem.FriendsScreenShimmer
import com.freewhen.ui.mvi.ObserveAsEvents

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsScreen(
    viewModel: FriendsViewModel = hiltViewModel(),
) {
    val state = viewModel.viewState
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val activity = context as? Activity

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val contactsGranted = result[Manifest.permission.READ_CONTACTS] == true
        if (contactsGranted) {
            viewModel.onIntent(FriendsIntent.OnContactsPermissionGranted)
        } else {
            val permanentlyDenied = activity?.let {
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    it,
                    Manifest.permission.READ_CONTACTS,
                )
            } == true
            viewModel.onIntent(
                FriendsIntent.OnContactsPermissionDenied(permanentlyDenied = permanentlyDenied),
            )
        }
    }

    ObserveAsEvents(viewModel.effect) { effect ->
        when (effect) {
            is FriendsEffect.OpenFriendCalendar ->
                navigator.navigate(
                    NavRoutes.friendMonth(
                        friendId = effect.friendId,
                        friendName = effect.friendName,
                        grant = effect.grant.name,
                    ),
                )
            FriendsEffect.RequestContactsPermission ->
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.READ_CONTACTS,
                        Manifest.permission.READ_PHONE_NUMBERS,
                        Manifest.permission.READ_PHONE_STATE,
                    ),
                )
            is FriendsEffect.ShareInvite -> {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, effect.text)
                }
                context.startActivity(
                    Intent.createChooser(send, effect.chooserTitle),
                )
            }
            is FriendsEffect.OpenCommonWindow ->
                navigator.navigate(NavRoutes.commonWindow(effect.preselectFriendId))
        }
    }

    val handlers = remember(viewModel) {
        FriendsHandlers(
            onFriend = { viewModel.onIntent(FriendsIntent.OnFriendClick(it)) },
            onInvite = { viewModel.onIntent(FriendsIntent.OnInviteClick(it)) },
            onQuery = { viewModel.onIntent(FriendsIntent.OnQueryChanged(it)) },
            onRefresh = { viewModel.onIntent(FriendsIntent.OnSyncClick) },
            onCommonWindow = { viewModel.onIntent(FriendsIntent.OnCommonWindowClick) },
            onCommonWindowWithFriend = {
                viewModel.onIntent(FriendsIntent.OnCommonWindowWithFriend(it))
            },
            onConfirmRationale = {
                viewModel.onIntent(FriendsIntent.OnConfirmContactsRationale)
            },
            onDismissRationale = {
                viewModel.onIntent(FriendsIntent.OnDismissContactsRationale)
            },
        )
    }

    val listState = rememberLazyListState()
    val showShimmer = state.showListShimmer

    PullToRefreshBox(
        isRefreshing = state.isSyncing,
        onRefresh = handlers.onRefresh,
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Size.dp16)
                .padding(top = Size.dp8),
        ) {
            // Title + sync icon live in MainScreen FreeWhenTopBar.
            CommonWindowHero(
                onClick = handlers.onCommonWindow,
                enabled = !showShimmer,
                modifier = Modifier.padding(bottom = Size.dp12),
            )

            FreeWhenSearchField(
                query = state.query,
                onQueryChange = handlers.onQuery,
                placeholder = stringResource(R.string.friends_search_placeholder),
                modifier = Modifier.padding(bottom = Size.dp12),
                enabled = !showShimmer,
            )

            Crossfade(
                targetState = showShimmer,
                modifier = Modifier.weight(1f),
                animationSpec = tween(280),
                label = "friends_sync",
            ) { loading ->
                if (loading) {
                    FriendsScreenShimmer(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = Size.dp16),
                    )
                } else {
                    FriendsListContent(
                        state = state,
                        listState = listState,
                        onFriend = handlers.onFriend,
                        onInvite = handlers.onInvite,
                        onCommonWindowWithFriend = handlers.onCommonWindowWithFriend,
                    )
                }
            }

        }
    }

    if (state.showContactsRationale) {
        AlertDialog(
            onDismissRequest = handlers.onDismissRationale,
            containerColor = FreeWhenColors.Surface,
            title = {
                Text(
                    text = stringResource(R.string.friends_contacts_permission_title),
                    color = FreeWhenColors.Ink,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.friends_contacts_permission_body),
                    color = FreeWhenColors.Ink,
                )
            },
            confirmButton = {
                TextButton(onClick = handlers.onConfirmRationale) {
                    Text(
                        text = stringResource(R.string.friends_contacts_permission_allow),
                        color = FreeWhenColors.Olive,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = handlers.onDismissRationale) {
                    Text(
                        text = stringResource(R.string.calendar_cancel),
                        color = FreeWhenColors.Ink.copy(alpha = 0.7f),
                    )
                }
            },
        )
    }
}

@Composable
private fun CommonWindowHero(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(FreeWhenShape.Card)
            .background(FreeWhenColors.Olive)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = Size.dp16, vertical = Size.dp14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.common_window_hero_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.OnOlive,
            )
            Text(
                text = stringResource(R.string.common_window_hero_sub),
                style = MaterialTheme.typography.bodySmall,
                color = FreeWhenColors.OnOlive.copy(alpha = 0.85f),
            )
        }
        Text(
            text = "→",
            style = MaterialTheme.typography.titleLarge,
            color = FreeWhenColors.OnOlive,
            modifier = Modifier.padding(start = Size.dp8),
        )
    }
}

@Composable
private fun FriendsListContent(
    state: FriendsState,
    listState: LazyListState,
    onFriend: (FriendUiModel) -> Unit,
    onInvite: (FriendUiModel) -> Unit,
    onCommonWindowWithFriend: (FriendUiModel) -> Unit,
) {
    val myTime = state.myTimeFriends
    val contacts = state.phoneContacts
    val emptyAll = state.friends.isEmpty()
    val emptySearch = state.friends.isNotEmpty() &&
        myTime.isEmpty() &&
        contacts.isEmpty() &&
        state.query.isNotBlank()

    when {
        emptyAll && state.errorMessage.isBlank() ->
            Text(
                text = stringResource(R.string.friends_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = FreeWhenColors.Ink.copy(alpha = 0.65f),
                modifier = Modifier.padding(top = Size.dp8),
            )
        emptySearch ->
            Text(
                text = stringResource(R.string.friends_empty_search),
                style = MaterialTheme.typography.bodyMedium,
                color = FreeWhenColors.Ink.copy(alpha = 0.65f),
                modifier = Modifier.padding(top = Size.dp8),
            )
        else ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = Size.dp16),
                verticalArrangement = Arrangement.spacedBy(Size.dp8),
            ) {
                if (myTime.isNotEmpty()) {
                    item(key = "header_mytime") {
                        FreeWhenSectionLabel(
                            text = stringResource(R.string.friends_section_mytime),
                        )
                    }
                    items(myTime, key = { "m_${it.id}" }) { friend ->
                        FreeWhenPersonRow(
                            title = friend.name,
                            subtitle = friend.todayHint.ifBlank { grantLabel(friend.grant) },
                            initials = friend.name.take(1),
                            onClick = { onFriend(friend) },
                            trailing = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(Size.dp6),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    FreeWhenCompactChip(
                                        text = stringResource(R.string.common_window_with_friend),
                                        modifier = Modifier.clickable {
                                            onCommonWindowWithFriend(friend)
                                        },
                                    )
                                    FreeWhenCompactChip(
                                        text = grantChipLabel(friend.grant),
                                    )
                                }
                            },
                        )
                    }
                }
                if (contacts.isNotEmpty()) {
                    item(key = "header_contacts") {
                        FreeWhenSectionLabel(
                            text = stringResource(R.string.friends_section_contacts),
                            modifier = if (myTime.isNotEmpty()) {
                                Modifier.padding(top = Size.dp8)
                            } else {
                                Modifier
                            },
                        )
                    }
                    items(contacts, key = { "c_${it.id}" }) { friend ->
                        FreeWhenPersonRow(
                            title = friend.name,
                            subtitle = friend.todayHint.ifBlank {
                                grantLabel(FriendGrant.NONE)
                            },
                            initials = friend.name.take(1),
                            mutedAvatar = true,
                            onClick = { onInvite(friend) },
                            trailing = {
                                Text(
                                    text = stringResource(R.string.friends_invite),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = FreeWhenColors.Olive,
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onInvite(friend) },
                                    ),
                                )
                            },
                        )
                    }
                }
            }
    }
}

@Composable
private fun grantLabel(grant: FriendGrant): String =
    when (grant) {
        FriendGrant.FULL -> stringResource(R.string.friends_grant_full)
        FriendGrant.FREE_BUSY -> stringResource(R.string.friends_grant_free_busy)
        FriendGrant.NONE -> stringResource(R.string.friends_grant_none)
    }

@Composable
private fun grantChipLabel(grant: FriendGrant): String =
    when (grant) {
        FriendGrant.FULL -> stringResource(R.string.friends_grant_chip_full)
        FriendGrant.FREE_BUSY -> stringResource(R.string.friends_grant_chip_status)
        FriendGrant.NONE -> stringResource(R.string.friends_invite)
    }

private data class FriendsHandlers(
    val onFriend: (FriendUiModel) -> Unit,
    val onInvite: (FriendUiModel) -> Unit,
    val onQuery: (String) -> Unit,
    val onRefresh: () -> Unit,
    val onCommonWindow: () -> Unit,
    val onCommonWindowWithFriend: (FriendUiModel) -> Unit,
    val onConfirmRationale: () -> Unit,
    val onDismissRationale: () -> Unit,
)
