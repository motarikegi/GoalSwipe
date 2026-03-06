package com.motarikegi.goalswipe.ui.navigation

data class TopNavAction(
    val label: String,
    val route: String,
)

private val defaultTopNavigationActions = listOf(
    TopNavAction(label = "HOME", route = Routes.Home),
    TopNavAction(label = "今日", route = Routes.Daily),
    TopNavAction(label = "週間", route = Routes.Weekly),
    TopNavAction(label = "月間", route = Routes.Monthly),
    TopNavAction(label = "役割", route = Routes.Roles),
)

fun buildTopNavActions(currentRoute: String): List<TopNavAction> {
    val normalizedRoute = currentRoute.trim()
    return when (normalizedRoute) {
        Routes.Home -> listOf(
            TopNavAction(label = "今日", route = Routes.Daily),
            TopNavAction(label = "週間", route = Routes.Weekly),
            TopNavAction(label = "月間", route = Routes.Monthly),
            TopNavAction(label = "役割", route = Routes.Roles),
        )

        Routes.Daily -> listOf(
            TopNavAction(label = "HOME", route = Routes.Home),
            TopNavAction(label = "週間", route = Routes.Weekly),
            TopNavAction(label = "月間", route = Routes.Monthly),
            TopNavAction(label = "役割", route = Routes.Roles),
        )

        Routes.Weekly -> listOf(
            TopNavAction(label = "HOME", route = Routes.Home),
            TopNavAction(label = "今日", route = Routes.Daily),
            TopNavAction(label = "月間", route = Routes.Monthly),
            TopNavAction(label = "役割", route = Routes.Roles),
        )

        Routes.Monthly -> listOf(
            TopNavAction(label = "HOME", route = Routes.Home),
            TopNavAction(label = "今日", route = Routes.Daily),
            TopNavAction(label = "週間", route = Routes.Weekly),
            TopNavAction(label = "役割", route = Routes.Roles),
        )

        Routes.Roles -> listOf(
            TopNavAction(label = "HOME", route = Routes.Home),
            TopNavAction(label = "今日", route = Routes.Daily),
            TopNavAction(label = "週間", route = Routes.Weekly),
            TopNavAction(label = "月間", route = Routes.Monthly),
        )

        else -> defaultTopNavigationActions
    }
}
