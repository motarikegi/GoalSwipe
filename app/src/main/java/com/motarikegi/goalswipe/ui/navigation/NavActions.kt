package com.motarikegi.goalswipe.ui.navigation

data class TopNavAction(
    val label: String,
    val route: String,
)

private val topNavigationActions = listOf(
    TopNavAction(label = "HOME", route = Routes.Home),
    TopNavAction(label = "今日", route = Routes.Daily),
    TopNavAction(label = "週間", route = Routes.Weekly),
    TopNavAction(label = "月間", route = Routes.Monthly),
    TopNavAction(label = "ガント", route = Routes.MonthlyGantt),
    TopNavAction(label = "役割", route = Routes.Roles),
    TopNavAction(label = "管理", route = Routes.Milestones),
)

fun buildTopNavActions(currentRoute: String): List<TopNavAction> {
    return topNavigationActions
}
