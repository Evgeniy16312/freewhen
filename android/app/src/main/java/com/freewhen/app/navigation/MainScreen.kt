package com.freewhen.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material3.Icon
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
import com.freewhen.app.BuildConfig
import com.freewhen.app.R
import com.freewhen.feature.calendar.presentation.friends.FriendsScreen
import com.freewhen.feature.calendar.presentation.month.MonthScreen
import com.freewhen.feature.calendar.presentation.notifications.NotificationsScreen
import com.freewhen.feature.calendar.presentation.settings.SettingsScreen
import com.freewhen.ui.components.FreeWhenScaffold
import com.freewhen.ui.components.FreeWhenTopBar
import com.freewhen.ui.designsystem.AtmosphereBackground
import com.freewhen.ui.designsystem.FreeWhenColors

private enum class MainTab(
    val labelRes: Int,
    val icon: ImageVector,
) {
    Friends(
        labelRes = R.string.tab_friends,
        icon = Icons.Outlined.PeopleOutline,
    ),
    Calendar(
        labelRes = R.string.tab_calendar,
        icon = Icons.Outlined.CalendarMonth,
    ),
    Notifications(
        labelRes = R.string.tab_feed,
        icon = Icons.Outlined.Notifications,
    ),
    More(
        labelRes = R.string.tab_more,
        icon = Icons.Outlined.MoreHoriz,
    ),
}

@Composable
fun MainScreen() {
    var tab by rememberSaveable { mutableStateOf(MainTab.Calendar.name) }
    val selected = MainTab.valueOf(tab)

    Box(modifier = Modifier.fillMaxSize()) {
        AtmosphereBackground()
        FreeWhenScaffold(
            containerColor = Color.Transparent,
            topBar = { FreeWhenTopBar() },
            bottomBar = {
                NavigationBar(
                    containerColor = FreeWhenColors.Glass,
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
                    MainTab.Friends -> FriendsScreen()
                    MainTab.Calendar -> MonthScreen()
                    MainTab.Notifications -> NotificationsScreen()
                    MainTab.More -> SettingsScreen(versionName = BuildConfig.VERSION_NAME)
                }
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
