package com.freewhen.core.navigationapi

import androidx.compose.runtime.staticCompositionLocalOf

interface Navigator {
    fun navigate(route: String)

    fun navigateAndClearBackStack(
        route: String,
        popUpToRoute: String,
    )

    fun navigateUp(): Boolean
}

val LocalNavigator = staticCompositionLocalOf<Navigator> {
    error("Navigator not provided")
}
