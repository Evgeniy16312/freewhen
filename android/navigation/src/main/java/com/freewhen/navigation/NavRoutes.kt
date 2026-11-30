package com.freewhen.navigation

object NavRoutes {
    const val AUTH = "auth"
    const val MY_CALENDAR = "myCalendar"
    const val DAY = "day/{date}"
    const val THREAD_DAY = "thread/day/{date}"
    const val THREAD_SLOT = "thread/slot/{slotId}"

    fun day(dateIso: String): String = "day/$dateIso"
    fun threadDay(dateIso: String): String = "thread/day/$dateIso"
    fun threadSlot(slotId: String): String = "thread/slot/$slotId"
}

data class StaticRoute(
    val route: String,
)

object AuthRoutes {
    val Root = StaticRoute(NavRoutes.AUTH)
}

object CalendarRoutes {
    val MyCalendar = StaticRoute(NavRoutes.MY_CALENDAR)
    val Day = StaticRoute(NavRoutes.DAY)
    val ThreadDay = StaticRoute(NavRoutes.THREAD_DAY)
    val ThreadSlot = StaticRoute(NavRoutes.THREAD_SLOT)
}
