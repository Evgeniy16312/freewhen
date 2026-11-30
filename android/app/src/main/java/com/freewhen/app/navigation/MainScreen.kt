package com.freewhen.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.stringResource
import com.freewhen.app.BuildConfig
import com.freewhen.app.R
import com.freewhen.feature.calendar.presentation.friends.FriendsScreen
import com.freewhen.feature.calendar.presentation.month.MonthScreen
import com.freewhen.feature.calendar.presentation.notifications.NotificationsScreen
import com.freewhen.feature.calendar.presentation.settings.SettingsScreen
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.designsystem.FreeWhenColors

private enum class MainTab {
    Friends,
    Calendar,
    Notifications,
    More,
}

@Composable
fun MainScreen() {
    var tab by rememberSaveable { mutableStateOf(MainTab.Calendar.name) }
    val selected = MainTab.valueOf(tab)

    FreeWhenScaffold(
        bottomBar = {
            NavigationBar(containerColor = FreeWhenColors.Surface) {
                NavigationBarItem(
                    selected = selected == MainTab.Friends,
                    onClick = { tab = MainTab.Friends.name },
                    icon = {},
                    label = { Text(stringResource(R.string.tab_friends)) },
                    colors = navColors(),
                )
                NavigationBarItem(
                    selected = selected == MainTab.Calendar,
                    onClick = { tab = MainTab.Calendar.name },
                    icon = {},
                    label = { Text(stringResource(R.string.tab_calendar)) },
                    colors = navColors(),
                )
                NavigationBarItem(
                    selected = selected == MainTab.Notifications,
                    onClick = { tab = MainTab.Notifications.name },
                    icon = {},
                    label = { Text(stringResource(R.string.tab_notifications)) },
                    colors = navColors(),
                )
                NavigationBarItem(
                    selected = selected == MainTab.More,
                    onClick = { tab = MainTab.More.name },
                    icon = {},
                    label = { Text(stringResource(R.string.tab_more)) },
                    colors = navColors(),
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (selected) {
                MainTab.Friends -> FriendsScreen()
                MainTab.Calendar -> MonthScreen()
                MainTab.Notifications -> NotificationsScreen()
                MainTab.More -> SettingsScreen(versionName = BuildConfig.VERSION_NAME)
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
        unselectedIconColor = FreeWhenColors.Ink.copy(alpha = 0.55f),
        unselectedTextColor = FreeWhenColors.Ink.copy(alpha = 0.55f),
    )
