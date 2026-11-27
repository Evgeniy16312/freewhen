package com.freewhen.navigation

object NavRoutes {
    const val AUTH = "auth"
    const val HOME = "home"
}

data class StaticRoute(
    val route: String,
)

object AuthRoutes {
    val Root = StaticRoute(NavRoutes.AUTH)
}

object HomeRoutes {
    val Root = StaticRoute(NavRoutes.HOME)
}
