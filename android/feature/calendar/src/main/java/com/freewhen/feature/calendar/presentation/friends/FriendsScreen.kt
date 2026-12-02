package com.freewhen.feature.calendar.presentation.friends

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.mvi.ObserveAsEvents
import com.freewhen.ui.mvi.StatusState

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
            onSync = { viewModel.onIntent(FriendsIntent.OnSyncClick) },
            onFriend = { viewModel.onIntent(FriendsIntent.OnFriendClick(it)) },
            onConfirmRationale = {
                viewModel.onIntent(FriendsIntent.OnConfirmContactsRationale)
            },
            onDismissRationale = {
                viewModel.onIntent(FriendsIntent.OnDismissContactsRationale)
            },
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
            Text(
                text = stringResource(R.string.friends_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = FreeWhenColors.Ink,
            )
            Text(
                text = stringResource(R.string.friends_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = FreeWhenColors.Ink.copy(alpha = 0.65f),
            )
            Button(
                onClick = handlers.onSync,
                colors = ButtonDefaults.buttonColors(
                    containerColor = FreeWhenColors.Olive,
                    contentColor = FreeWhenColors.OnOlive,
                ),
            ) {
                Text(stringResource(R.string.friends_sync))
            }

            if (state.status is StatusState.Loading && state.friends.isEmpty()) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = FreeWhenColors.Olive,
                )
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(Size.dp8)) {
                items(state.friends, key = { friend -> friend.id }) { friend ->
                    FriendRow(friend = friend, onClick = { handlers.onFriend(friend) })
                }
            }

            if (state.errorMessage.isNotBlank()) {
                Text(text = state.errorMessage, color = FreeWhenColors.Danger)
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
private fun FriendRow(
    friend: FriendUiModel,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Size.dp12))
            .background(FreeWhenColors.Surface)
            .clickable(onClick = onClick)
            .padding(Size.dp16),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Size.dp4)) {
            Text(
                text = friend.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = FreeWhenColors.Ink,
            )
            Text(
                text = friend.todayHint,
                style = MaterialTheme.typography.bodySmall,
                color = FreeWhenColors.Olive,
            )
            Text(
                text = grantLabel(friend.grant),
                style = MaterialTheme.typography.labelSmall,
                color = FreeWhenColors.Ink.copy(alpha = 0.55f),
            )
        }
        Text(
            text = stringResource(R.string.friends_open_calendar),
            color = FreeWhenColors.Olive,
            style = MaterialTheme.typography.labelLarge,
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
    val onSync: () -> Unit,
    val onFriend: (FriendUiModel) -> Unit,
    val onConfirmRationale: () -> Unit,
    val onDismissRationale: () -> Unit,
)
