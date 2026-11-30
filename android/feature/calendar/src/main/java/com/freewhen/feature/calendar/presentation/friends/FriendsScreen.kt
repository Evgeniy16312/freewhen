package com.freewhen.feature.calendar.presentation.friends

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.feature.calendar.R
import com.freewhen.navigation.NavRoutes
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.designsystem.FreeWhenColors

data class FriendStub(
    val id: String,
    val name: String,
    val todayHint: String,
)

@Composable
fun FriendsScreen() {
    val navigator = LocalNavigator.current
    val friends = remember {
        listOf(
            FriendStub("anna", "Анна", "свободна вечером"),
            FriendStub("maxim", "Максим", "занят сегодня"),
            FriendStub("olga", "Ольга", "свободна днём"),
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
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(Size.dp8),
            ) {
                items(friends, key = { friend -> friend.id }) { friend ->
                    FriendRow(
                        friend = friend,
                        onClick = {
                            navigator.navigate(
                                NavRoutes.friendMonth(
                                    friendId = friend.id,
                                    friendName = friend.name,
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
private fun FriendRow(
    friend: FriendStub,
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
        }
        Text(
            text = stringResource(R.string.friends_open_calendar),
            color = FreeWhenColors.Olive,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
