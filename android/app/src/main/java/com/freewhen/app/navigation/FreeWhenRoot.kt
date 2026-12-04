package com.freewhen.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.feature.auth.navigation.buildAuthGraph
import com.freewhen.feature.calendar.navigation.buildCalendarGraph
import com.freewhen.navigation.AuthRoutes
import com.freewhen.navigation.MainRoutes
import com.freewhen.ui.designsystem.AtmosphereBackground
import com.freewhen.ui.designsystem.BootScreenShimmer
import com.freewhen.ui.mvi.ObserveAsEvents

@Composable
fun FreeWhenRoot(
    viewModel: RootViewModel = hiltViewModel(),
) {
    val startDestination by viewModel.startDestination.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        AtmosphereBackground()

        if (startDestination == null) {
            BootScreenShimmer(modifier = Modifier.fillMaxSize())
        } else {
            val navController = rememberNavController()
            val navigator = remember(navController) { ComposeNavigator(navController) }

            ObserveAsEvents(viewModel.forceAuth) {
                // Full reset: deleted account / expired token while already inside the app.
                navController.navigate(AuthRoutes.Root.route) {
                    popUpTo(navController.graph.id) {
                        inclusive = true
                    }
                    launchSingleTop = true
                }
            }

            CompositionLocalProvider(LocalNavigator provides navigator) {
                NavHost(
                    navController = navController,
                    startDestination = startDestination!!,
                ) {
                    buildAuthGraph()
                    composable(route = MainRoutes.Root.route) {
                        MainScreen()
                    }
                    buildCalendarGraph()
                }
            }
        }
    }
}
