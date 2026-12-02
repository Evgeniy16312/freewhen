package com.freewhen.feature.calendar.presentation.friends

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.feature.calendar.R
import com.freewhen.navigation.NavRoutes
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.designsystem.FriendsScreenShimmer
import com.freewhen.ui.mvi.ObserveAsEvents

@Composable
fun FriendsScreen(
    viewModel: FriendsViewModel = hiltViewModel(),
) {
    val state = viewModel.viewState
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val activity = context as? Activity

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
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
                permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    val handlers = remember(viewModel) {
        FriendsHandlers(
            onFriend = { viewModel.onIntent(FriendsIntent.OnFriendClick(it)) },
            onQuery = { viewModel.onIntent(FriendsIntent.OnQueryChanged(it)) },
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Size.dp16),
    ) {
        SearchField(
            query = state.query,
            onQueryChange = handlers.onQuery,
            modifier = Modifier.padding(top = Size.dp8, bottom = Size.dp12),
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
                )
            }
        }

        if (state.errorMessage.isNotBlank()) {
            Text(
                text = state.errorMessage,
                color = FreeWhenColors.Danger,
                modifier = Modifier.padding(vertical = Size.dp8),
            )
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
private fun FriendsListContent(
    state: FriendsState,
    listState: LazyListState,
    onFriend: (FriendUiModel) -> Unit,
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
                        SectionHeader(
                            title = stringResource(R.string.friends_section_mytime),
                            count = myTime.size,
                        )
                    }
                    items(myTime, key = { "m_${it.id}" }) { friend ->
                        MyTimeFriendRow(
                            friend = friend,
                            onClick = { onFriend(friend) },
                        )
                    }
                }
                if (contacts.isNotEmpty()) {
                    item(key = "header_contacts") {
                        SectionHeader(
                            title = stringResource(R.string.friends_section_contacts),
                            hint = stringResource(R.string.friends_section_contacts_hint),
                            modifier = Modifier.padding(
                                top = if (myTime.isNotEmpty()) Size.dp8 else 0.dp,
                            ),
                        )
                    }
                    items(contacts, key = { "c_${it.id}" }) { friend ->
                        CompactContactRow(
                            friend = friend,
                            onClick = { onFriend(friend) },
                        )
                    }
                }
            }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(Size.dp16)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(FreeWhenColors.Surface.copy(alpha = 0.92f))
            .border(Size.dp1, FreeWhenColors.Line.copy(alpha = 0.35f), shape)
            .padding(horizontal = Size.dp12, vertical = Size.dp12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Size.dp8),
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = FreeWhenColors.Ink.copy(alpha = if (enabled) 0.55f else 0.35f),
            modifier = Modifier.size(Size.dp16),
        )
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(R.string.friends_search_hint),
                    color = FreeWhenColors.Ink.copy(alpha = 0.45f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                enabled = enabled,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = FreeWhenColors.Ink.copy(alpha = if (enabled) 1f else 0.55f),
                ),
                cursorBrush = SolidColor(FreeWhenColors.Olive),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    hint: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Size.dp4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = FreeWhenColors.Olive,
        )
        Spacer(modifier = Modifier.weight(1f))
        when {
            count != null ->
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = FreeWhenColors.Ink.copy(alpha = 0.55f),
                )
            !hint.isNullOrBlank() ->
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelMedium,
                    color = FreeWhenColors.Ink.copy(alpha = 0.55f),
                )
        }
    }
}

@Composable
private fun MyTimeFriendRow(
    friend: FriendUiModel,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(Size.dp16)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(FreeWhenColors.Olive.copy(alpha = 0.12f))
            .border(Size.dp1, FreeWhenColors.Olive.copy(alpha = 0.28f), shape)
            .clickable(onClick = onClick)
            .padding(Size.dp12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Size.dp12),
    ) {
        Avatar(letter = friend.name.take(1), large = true)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = friend.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = FreeWhenColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = friend.todayHint.ifBlank { grantLabel(friend.grant) },
                style = MaterialTheme.typography.bodySmall,
                color = FreeWhenColors.Olive,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = stringResource(R.string.friends_open_calendar),
            modifier = Modifier
                .clip(RoundedCornerShape(Size.dp24))
                .background(FreeWhenColors.Olive)
                .padding(horizontal = Size.dp12, vertical = Size.dp8),
            color = FreeWhenColors.OnOlive,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun CompactContactRow(
    friend: FriendUiModel,
    onClick: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = Size.dp8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Size.dp12),
        ) {
            Avatar(letter = friend.name.take(1), large = false)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = friend.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = FreeWhenColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = friend.todayHint.ifBlank { grantLabel(FriendGrant.NONE) },
                    style = MaterialTheme.typography.labelSmall,
                    color = FreeWhenColors.Ink.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(R.string.friends_invite),
                modifier = Modifier
                    .clip(RoundedCornerShape(Size.dp24))
                    .background(FreeWhenColors.Glass)
                    .padding(horizontal = Size.dp8, vertical = Size.dp4),
                style = MaterialTheme.typography.labelSmall,
                color = FreeWhenColors.Ink.copy(alpha = 0.7f),
            )
        }
        HorizontalDivider(color = FreeWhenColors.Line.copy(alpha = 0.25f))
    }
}

@Composable
private fun Avatar(
    letter: String,
    large: Boolean,
) {
    val size = if (large) Size.dp32 else Size.dp24
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(if (large) Size.dp12 else Size.dp8))
            .background(FreeWhenColors.OliveMuted),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter.uppercase(),
            fontWeight = FontWeight.Bold,
            color = FreeWhenColors.Olive,
            style = if (large) {
                MaterialTheme.typography.titleSmall
            } else {
                MaterialTheme.typography.labelMedium
            },
        )
    }
}

@Composable
private fun grantLabel(grant: FriendGrant): String =
    when (grant) {
        FriendGrant.FULL -> stringResource(R.string.friends_grant_full)
        FriendGrant.FREE_BUSY -> stringResource(R.string.friends_grant_free_busy)
        FriendGrant.NONE -> stringResource(R.string.friends_grant_none)
    }

private data class FriendsHandlers(
    val onFriend: (FriendUiModel) -> Unit,
    val onQuery: (String) -> Unit,
    val onConfirmRationale: () -> Unit,
    val onDismissRationale: () -> Unit,
)
