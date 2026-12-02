package com.freewhen.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.feature.auth.navigation.buildAuthGraph
import com.freewhen.feature.calendar.navigation.buildCalendarGraph
import com.freewhen.navigation.MainRoutes
import com.freewhen.ui.designsystem.AtmosphereBackground
import com.freewhen.ui.designsystem.FreeWhenColors

@Composable
fun FreeWhenRoot(
    viewModel: RootViewModel = hiltViewModel(),
) {
    val startDestination by viewModel.startDestination.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        AtmosphereBackground()

        if (startDestination == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = FreeWhenColors.Olive)
            }
        } else {
            val navController = rememberNavController()
            val navigator = remember(navController) { ComposeNavigator(navController) }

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
