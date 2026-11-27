package com.freewhen.feature.auth.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.freewhen.feature.auth.presentation.compose.AuthScreen
import com.freewhen.navigation.AuthRoutes

fun NavGraphBuilder.buildAuthGraph() {
    composable(route = AuthRoutes.Root.route) {
        AuthScreen()
    }
}
