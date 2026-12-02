package com.freewhen.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.freewhen.app.BuildConfig
import com.freewhen.app.R
import com.freewhen.feature.calendar.presentation.friends.FriendsIntent
import com.freewhen.feature.calendar.presentation.friends.FriendsScreen
import com.freewhen.feature.calendar.presentation.friends.FriendsViewModel
import com.freewhen.feature.calendar.presentation.month.MonthScreen
import com.freewhen.feature.calendar.presentation.notifications.NotificationsIntent
import com.freewhen.feature.calendar.presentation.notifications.NotificationsScreen
import com.freewhen.feature.calendar.presentation.notifications.NotificationsViewModel
import com.freewhen.feature.calendar.presentation.settings.ProfileScreen
import com.freewhen.feature.calendar.presentation.settings.SettingsIntent
import com.freewhen.feature.calendar.presentation.settings.SettingsViewModel
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.components.FreeWhenTopBar
import com.freewhen.ui.designsystem.ButtonContentLoader
import com.freewhen.ui.designsystem.FreeWhenColors
import com.freewhen.ui.designsystem.ThemeToggleButton
import com.freewhen.feature.calendar.R as CalendarR

private enum class MainTab(
    val labelRes: Int,
    val icon: ImageVector,
) {
    Calendar(
        labelRes = R.string.tab_calendar,
        icon = Icons.Outlined.CalendarMonth,
    ),
    Friends(
        labelRes = R.string.tab_friends,
        icon = Icons.Outlined.PeopleOutline,
    ),
    Notifications(
        labelRes = R.string.tab_feed,
        icon = Icons.Outlined.Notifications,
    ),
    Profile(
        labelRes = R.string.tab_profile,
        icon = Icons.Outlined.PersonOutline,
    ),
}

@Composable
fun MainScreen(
    friendsViewModel: FriendsViewModel = hiltViewModel(),
    profileViewModel: SettingsViewModel = hiltViewModel(),
    notificationsViewModel: NotificationsViewModel = hiltViewModel(),
) {
    var tab by rememberSaveable { mutableStateOf(MainTab.Calendar.name) }
    val selected = MainTab.valueOf(tab)

    FreeWhenScaffold(
        containerColor = Color.Transparent,
        topBar = {
            when (selected) {
                MainTab.Friends -> {
                    val syncing = friendsViewModel.viewState.isSyncing
                    FreeWhenTopBar(
                        title = stringResource(selected.labelRes),
                        actions = {
                            IconButton(
                                onClick = {
                                    if (!syncing) {
                                        friendsViewModel.onIntent(FriendsIntent.OnSyncClick)
                                    }
                                },
                                enabled = !syncing,
                            ) {
                                if (syncing) {
                                    ButtonContentLoader(
                                        size = 20.dp,
                                        color = FreeWhenColors.Olive,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Sync,
                                        contentDescription = stringResource(
                                            CalendarR.string.friends_sync_cd,
                                        ),
                                        tint = FreeWhenColors.Ink,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        },
                    )
                }
                MainTab.Notifications -> {
                    val filterActive = notificationsViewModel.viewState.hasActiveFilter
                    FreeWhenTopBar(
                        title = stringResource(selected.labelRes),
                        actions = {
                            IconButton(
                                onClick = {
                                    notificationsViewModel.onIntent(
                                        NotificationsIntent.OnFilterClick,
                                    )
                                },
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (filterActive) {
                                            Badge(containerColor = FreeWhenColors.Olive)
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FilterList,
                                        contentDescription = stringResource(
                                            CalendarR.string.notifications_filter_cd,
                                        ),
                                        tint = FreeWhenColors.Ink,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        },
                    )
                }
                MainTab.Profile ->
                    FreeWhenTopBar(
                        title = stringResource(selected.labelRes),
                        actions = {
                            IconButton(
                                onClick = {
                                    profileViewModel.onIntent(SettingsIntent.OnEditClick)
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(CalendarR.string.profile_edit_cd),
                                    tint = FreeWhenColors.Ink,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        },
                    )
                else ->
                    FreeWhenTopBar(
                        title = stringResource(selected.labelRes),
                        actions = { ThemeToggleButton() },
                    )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = FreeWhenColors.Surface.copy(alpha = 0.92f),
                contentColor = FreeWhenColors.Ink,
            ) {
                MainTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = selected == item,
                        onClick = { tab = item.name },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = stringResource(item.labelRes),
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(item.labelRes),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        alwaysShowLabel = true,
                        colors = navColors(),
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (selected) {
                MainTab.Friends -> FriendsScreen(viewModel = friendsViewModel)
                MainTab.Calendar -> MonthScreen()
                MainTab.Notifications -> NotificationsScreen(viewModel = notificationsViewModel)
                MainTab.Profile -> ProfileScreen(
                    versionName = BuildConfig.VERSION_NAME,
                    viewModel = profileViewModel,
                )
            }
        }
    }
}

@Composable
private fun navColors() =
    NavigationBarItemDefaults.colors(
        selectedIconColor = FreeWhenColors.Olive,
        selectedTextColor = FreeWhenColors.Olive,
        indicatorColor = FreeWhenColors.OliveMuted,
        unselectedIconColor = FreeWhenColors.Ink.copy(alpha = 0.72f),
        unselectedTextColor = FreeWhenColors.Ink.copy(alpha = 0.72f),
    )
