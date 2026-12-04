package com.freewhen.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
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
import com.freewhen.ui.components.ThemeToggleButton
import com.freewhen.ui.designsystem.FreeWhenBottomNav
import com.freewhen.ui.designsystem.FreeWhenBottomNavItem
import com.freewhen.ui.designsystem.FreeWhenEditIconButton
import com.freewhen.ui.designsystem.FreeWhenFilterIconButton
import com.freewhen.ui.designsystem.FreeWhenSyncIconButton

/** IC · 04: DateRange · Diversity · Campaign · Account */
private enum class MainTab(
    val labelRes: Int,
    val titleRes: Int,
    val icon: ImageVector,
) {
    Calendar(
        labelRes = R.string.tab_calendar,
        titleRes = R.string.tab_calendar_title,
        icon = Icons.Outlined.DateRange,
    ),
    Friends(
        labelRes = R.string.tab_friends,
        titleRes = R.string.tab_friends_title,
        icon = Icons.Outlined.Diversity3,
    ),
    Notifications(
        labelRes = R.string.tab_feed,
        titleRes = R.string.tab_feed_title,
        icon = Icons.Outlined.Campaign,
    ),
    Profile(
        labelRes = R.string.tab_profile,
        titleRes = R.string.tab_profile_title,
        icon = Icons.Outlined.AccountCircle,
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
    val friendsState = friendsViewModel.viewState
    val notificationsState = notificationsViewModel.viewState
    val profileState = profileViewModel.viewState
    val (tabErrorMessage, tabErrorEpoch) = when (selected) {
        MainTab.Friends -> friendsState.errorMessage to friendsState.errorEpoch
        MainTab.Notifications -> notificationsState.errorMessage to notificationsState.errorEpoch
        MainTab.Profile ->
            if (profileState.showEditProfile) {
                "" to 0
            } else {
                profileState.errorMessage to profileState.errorEpoch
            }
        MainTab.Calendar -> "" to 0
    }

    FreeWhenScaffold(
        containerColor = Color.Transparent,
        errorMessage = tabErrorMessage,
        errorEpoch = tabErrorEpoch,
        topBar = {
            FreeWhenTopBar(
                title = stringResource(selected.titleRes),
                actions = {
                    when (selected) {
                        MainTab.Calendar -> ThemeToggleButton()
                        MainTab.Friends ->
                            FreeWhenSyncIconButton(
                                onClick = {
                                    friendsViewModel.onIntent(FriendsIntent.OnSyncClick)
                                },
                                contentDescription = stringResource(R.string.tab_action_sync),
                                enabled = !friendsState.isSyncing,
                            )
                        MainTab.Notifications ->
                            FreeWhenFilterIconButton(
                                onClick = {
                                    notificationsViewModel.onIntent(
                                        NotificationsIntent.OnFilterClick,
                                    )
                                },
                                contentDescription = stringResource(R.string.tab_action_filter),
                            )
                        MainTab.Profile ->
                            FreeWhenEditIconButton(
                                onClick = {
                                    profileViewModel.onIntent(SettingsIntent.OnEditClick)
                                },
                                contentDescription = stringResource(R.string.tab_action_edit),
                            )
                    }
                },
            )
        },
        bottomBar = {
            FreeWhenBottomNav(
                items = MainTab.entries.map {
                    FreeWhenBottomNavItem(
                        id = it.name,
                        label = stringResource(it.labelRes),
                        icon = it.icon,
                    )
                },
                selectedId = selected.name,
                onSelect = { tab = it },
            )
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
