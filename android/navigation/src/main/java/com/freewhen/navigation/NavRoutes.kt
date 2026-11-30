package com.freewhen.navigation

object NavRoutes {
    const val AUTH = "auth"
    const val MY_CALENDAR = "myCalendar"
}

data class StaticRoute(
    val route: String,
)

object AuthRoutes {
    val Root = StaticRoute(NavRoutes.AUTH)
}

object CalendarRoutes {
    val MyCalendar = StaticRoute(NavRoutes.MY_CALENDAR)
}

@Deprecated("Use CalendarRoutes.MyCalendar", ReplaceWith("CalendarRoutes.MyCalendar"))
object HomeRoutes {
    val Root = CalendarRoutes.MyCalendar
}
