package com.freewhen.app.navigation

import androidx.navigation.NavHostController
import com.freewhen.core.navigationapi.Navigator

class ComposeNavigator(
    private val navController: NavHostController,
) : Navigator {
    override fun navigate(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    override fun navigateAndClearBackStack(
        route: String,
        popUpToRoute: String,
    ) {
        navController.navigate(route) {
            popUpTo(popUpToRoute) {
                inclusive = true
            }
            launchSingleTop = true
        }
    }

    override fun navigateUp(): Boolean = navController.navigateUp()
}
