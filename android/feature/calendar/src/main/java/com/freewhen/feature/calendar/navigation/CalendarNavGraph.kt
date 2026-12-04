package com.freewhen.feature.calendar.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.freewhen.feature.calendar.presentation.commonwindow.CommonWindowScreen
import com.freewhen.feature.calendar.presentation.day.DayScreen
import com.freewhen.feature.calendar.presentation.month.MonthScreen
import com.freewhen.feature.calendar.presentation.thread.ThreadScreen
import com.freewhen.navigation.CalendarRoutes

fun NavGraphBuilder.buildCalendarGraph() {
    composable(route = CalendarRoutes.MyCalendar.route) {
        MonthScreen()
    }
    composable(
        route = CalendarRoutes.CommonWindow.route,
        arguments = listOf(
            navArgument("preselect") {
                type = NavType.StringType
                defaultValue = ""
            },
        ),
    ) {
        CommonWindowScreen()
    }
    composable(
        route = CalendarRoutes.Day.route,
        arguments = listOf(navArgument("date") { type = NavType.StringType }),
    ) {
        DayScreen()
    }
    composable(
        route = CalendarRoutes.FriendMonth.route,
        arguments = listOf(
            navArgument("friendId") { type = NavType.StringType },
            navArgument("friendName") { type = NavType.StringType },
            navArgument("grant") { type = NavType.StringType },
        ),
    ) {
        MonthScreen()
    }
    composable(
        route = CalendarRoutes.FriendDay.route,
        arguments = listOf(
            navArgument("friendId") { type = NavType.StringType },
            navArgument("friendName") { type = NavType.StringType },
            navArgument("grant") { type = NavType.StringType },
            navArgument("date") { type = NavType.StringType },
        ),
    ) {
        DayScreen()
    }
    composable(
        route = CalendarRoutes.ThreadDay.route,
        arguments = listOf(navArgument("date") { type = NavType.StringType }),
    ) {
        ThreadScreen()
    }
    composable(
        route = CalendarRoutes.ThreadSlot.route,
        arguments = listOf(navArgument("slotId") { type = NavType.StringType }),
    ) {
        ThreadScreen()
    }
}
