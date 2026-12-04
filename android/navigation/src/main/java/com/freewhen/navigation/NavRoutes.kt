package com.freewhen.navigation

object NavRoutes {
    const val AUTH = "auth"
    const val MAIN = "main"
    const val MY_CALENDAR = "myCalendar"
    const val DAY = "day/{date}"
    const val FRIEND_MONTH = "friend/{friendId}/{friendName}/{grant}"
    const val FRIEND_DAY = "friend/{friendId}/{friendName}/{grant}/day/{date}"
    const val THREAD_DAY = "thread/day/{date}"
    const val THREAD_SLOT = "thread/slot/{slotId}"
    const val COMMON_WINDOW = "commonWindow?preselect={preselect}"

    fun day(dateIso: String): String = "day/$dateIso"

    fun commonWindow(preselectFriendId: String = ""): String =
        "commonWindow?preselect=${preselectFriendId.encodeRouteArg()}"

    fun friendMonth(
        friendId: String,
        friendName: String,
        grant: String = "FULL",
    ): String = "friend/$friendId/${friendName.encodeRouteArg()}/$grant"

    fun friendDay(
        friendId: String,
        dateIso: String,
        friendName: String,
        grant: String = "FULL",
    ): String = "friend/$friendId/${friendName.encodeRouteArg()}/$grant/day/$dateIso"

    fun threadDay(dateIso: String): String = "thread/day/$dateIso"

    fun threadSlot(slotId: String): String = "thread/slot/$slotId"

    private fun String.encodeRouteArg(): String =
        java.net.URLEncoder.encode(this, Charsets.UTF_8.name())
            .replace("+", "%20")
}

data class StaticRoute(
    val route: String,
)

object AuthRoutes {
    val Root = StaticRoute(NavRoutes.AUTH)
}

object MainRoutes {
    val Root = StaticRoute(NavRoutes.MAIN)
}

object CalendarRoutes {
    val MyCalendar = StaticRoute(NavRoutes.MY_CALENDAR)
    val Day = StaticRoute(NavRoutes.DAY)
    val FriendMonth = StaticRoute(NavRoutes.FRIEND_MONTH)
    val FriendDay = StaticRoute(NavRoutes.FRIEND_DAY)
    val ThreadDay = StaticRoute(NavRoutes.THREAD_DAY)
    val ThreadSlot = StaticRoute(NavRoutes.THREAD_SLOT)
    val CommonWindow = StaticRoute(NavRoutes.COMMON_WINDOW)
}
