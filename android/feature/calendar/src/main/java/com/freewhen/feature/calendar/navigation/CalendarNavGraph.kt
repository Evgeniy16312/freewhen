package com.freewhen.feature.calendar.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.freewhen.feature.calendar.presentation.compose.MyCalendarScreen
import com.freewhen.navigation.CalendarRoutes

fun NavGraphBuilder.buildCalendarGraph() {
    composable(route = CalendarRoutes.MyCalendar.route) {
        MyCalendarScreen()
    }
}
