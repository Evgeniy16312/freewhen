package com.freewhen.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.feature.auth.navigation.buildAuthGraph
import com.freewhen.feature.calendar.navigation.buildCalendarGraph
import com.freewhen.navigation.AuthRoutes
import com.freewhen.navigation.MainRoutes

@Composable
fun FreeWhenRoot() {
    val navController = rememberNavController()
    val navigator = remember(navController) { ComposeNavigator(navController) }

    CompositionLocalProvider(LocalNavigator provides navigator) {
        NavHost(
            navController = navController,
            startDestination = AuthRoutes.Root.route,
        ) {
            buildAuthGraph()
            composable(route = MainRoutes.Root.route) {
                MainScreen()
            }
            buildCalendarGraph()
        }
    }
}
