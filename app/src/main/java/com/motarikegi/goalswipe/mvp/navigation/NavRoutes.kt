package com.motarikegi.goalswipe.mvp.navigation

sealed class NavRoute(val route: String) {
    data object Onboarding: NavRoute("onboarding")
    data object Values: NavRoute("values")
    data object Missions: NavRoute("missions/{valueId}") { fun create(valueId: Long) = "missions/$valueId" }
    data object Goals: NavRoute("goals/{missionId}") { fun create(missionId: Long) = "goals/$missionId" }
    data object Monthly: NavRoute("monthly/{monthStart}") { fun create(monthStart: Long) = "monthly/$monthStart" }
    data object Weekly: NavRoute("weekly/{weekStart}") { fun create(weekStart: Long) = "weekly/$weekStart" }
    data object Daily: NavRoute("daily")
}

