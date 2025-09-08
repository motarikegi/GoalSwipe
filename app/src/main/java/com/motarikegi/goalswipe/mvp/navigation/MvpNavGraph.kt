package com.motarikegi.goalswipe.mvp.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.motarikegi.goalswipe.mvp.ui.*

@Composable
fun MvpNavGraph(nav: NavHostController) {
    NavHost(navController = nav, startDestination = NavRoute.Onboarding.route) {
        composable(NavRoute.Onboarding.route) { OnboardingScreen(onDone = { nav.navigate(NavRoute.Daily.route) }) }
        composable(NavRoute.Daily.route) { DailySkeletonScreen(onGoWeekly = { nav.navigate(NavRoute.Weekly.create(weekStartMillis())) }) }
        composable(NavRoute.Weekly.route) { WeeklySkeletonScreen(onGoMonthly = { nav.navigate(NavRoute.Monthly.create(monthStartMillis())) }) }
        composable(NavRoute.Monthly.route) { MonthlySkeletonScreen(onGoDaily = { nav.navigate(NavRoute.Daily.route) }) }
        composable(NavRoute.Values.route) { ValuesSkeletonScreen() }
    }
}

private fun weekStartMillis(): Long {
    val cal = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
        val dow = get(java.util.Calendar.DAY_OF_WEEK)
        val offset = if (dow == java.util.Calendar.SUNDAY) 6 else dow - java.util.Calendar.MONDAY
        add(java.util.Calendar.DAY_OF_MONTH, -offset)
    }
    return cal.timeInMillis
}

private fun monthStartMillis(): Long {
    val cal = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.DAY_OF_MONTH, 1)
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

