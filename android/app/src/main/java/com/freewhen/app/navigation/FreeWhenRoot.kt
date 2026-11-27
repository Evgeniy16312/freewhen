package com.freewhen.app.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.freewhen.app.R
import com.freewhen.core.navigationapi.LocalNavigator
import com.freewhen.core.uikit.Size
import com.freewhen.feature.auth.navigation.buildAuthGraph
import com.freewhen.navigation.AuthRoutes
import com.freewhen.navigation.HomeRoutes
import com.freewhen.ui.components.FreeWhenScaffold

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
            composable(route = HomeRoutes.Root.route) {
                HomePlaceholder()
            }
        }
    }
}

@Composable
private fun HomePlaceholder() {
    FreeWhenScaffold {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(it)
                .padding(Size.dp16),
            verticalArrangement = Arrangement.spacedBy(Size.dp8),
        ) {
            Text(
                text = stringResource(R.string.home_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = stringResource(R.string.home_subtitle),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
