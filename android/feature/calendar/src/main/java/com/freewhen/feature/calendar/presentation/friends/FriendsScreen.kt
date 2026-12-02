package com.freewhen.feature.calendar.presentation.friends

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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

    Column(
        modifier = Modifier
            .fillMaxSize()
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

        SyncButton(onClick = handlers.onSync)

        if (state.status is StatusState.Loading && state.friends.isEmpty()) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                color = FreeWhenColors.Olive,
            )
        }

        if (state.status !is StatusState.Loading && state.friends.isEmpty() && state.errorMessage.isBlank()) {
            Text(
                text = stringResource(R.string.friends_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = FreeWhenColors.Ink.copy(alpha = 0.65f),
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(Size.dp12)) {
            itemsIndexed(state.friends, key = { _, friend -> friend.id }) { _, friend ->
                FriendRow(
                    friend = friend,
                    onClick = { handlers.onFriend(friend) },
                )
            }
        }

        if (state.errorMessage.isNotBlank()) {
            Text(text = state.errorMessage, color = FreeWhenColors.Danger)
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
private fun SyncButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "sync_scale",
    )
    Button(
        onClick = onClick,
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale),
        shape = RoundedCornerShape(Size.dp24),
        colors = ButtonDefaults.buttonColors(
            containerColor = FreeWhenColors.Olive,
            contentColor = FreeWhenColors.OnOlive,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = Size.dp4,
            pressedElevation = Size.dp1,
        ),
    ) {
        Text(stringResource(R.string.friends_sync))
    }
}

@Composable
private fun FriendRow(
    friend: FriendUiModel,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(Size.dp16)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(FreeWhenColors.Glass)
            .border(width = Size.dp1, color = FreeWhenColors.Line.copy(alpha = 0.35f), shape = shape)
            .clickable(onClick = onClick)
            .padding(Size.dp16),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Size.dp12),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(Size.dp12))
                    .background(FreeWhenColors.OliveMuted)
                    .padding(horizontal = Size.dp12, vertical = Size.dp8),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = friend.name.take(1).uppercase(),
                    fontWeight = FontWeight.Bold,
                    color = FreeWhenColors.Olive,
                )
            }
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
        }
        if (friend.grant != FriendGrant.NONE) {
            Text(
                text = stringResource(R.string.friends_open_calendar),
                color = FreeWhenColors.Olive,
                style = MaterialTheme.typography.labelLarge,
            )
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

private data class FriendsHandlers(
    val onSync: () -> Unit,
    val onFriend: (FriendUiModel) -> Unit,
    val onConfirmRationale: () -> Unit,
    val onDismissRationale: () -> Unit,
)
