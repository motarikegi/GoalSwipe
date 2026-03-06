@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui.navigation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.motarikegi.goalswipe.ui.DailyScreen
import com.motarikegi.goalswipe.ui.MilestoneManagerScreen
import com.motarikegi.goalswipe.ui.MonthlyGanttScreen
import com.motarikegi.goalswipe.ui.MonthlyScreen
import com.motarikegi.goalswipe.ui.RolesScreen
import com.motarikegi.goalswipe.ui.WeeklyBoardScreen
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel

object Routes {
    const val Setup = "setup"
    const val Home = "home"
    const val Weekly = "weekly"
    const val Monthly = "monthly"
    const val MonthlyGantt = "monthly-gantt"
    const val Milestones = "milestones"
    const val Daily = "daily"
    const val Review = "review"
    const val Roles = "roles"
}

@Composable
fun AppNav(viewModel: TaskViewModel, modifier: Modifier = Modifier, startDestination: String = Routes.Daily) {
    val navController: NavHostController = rememberNavController()
    NavHost(navController = navController, startDestination = startDestination, modifier = modifier) {
        composable(Routes.Setup) { PlaceholderScreen(title = "セットアップ") }
        composable(Routes.Home) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("HOME") },
                        navigationIcon = { TopBarNavigationIcon(onBack = null) },
                        actions = {
                            TopNavigationActions(
                                currentRoute = Routes.Home,
                                onNavigate = { route -> navController.navigate(route) },
                            )
                        }
                    )
                }
            ) { inner ->
                com.motarikegi.goalswipe.ui.QuadrantHomeScreen(
                    viewModel = viewModel,
                    onOpenQuadrant = { q -> navController.navigate("quadrant/" + q.toString()) },
                    modifier = modifier.padding(inner)
                )
            }
        }
        composable(Routes.Weekly) {
            WeeklyBoardScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                topBarActions = {
                    TopNavigationActions(
                        currentRoute = Routes.Weekly,
                        onNavigate = { route -> navController.navigate(route) },
                    )
                }
            )
        }
        composable(Routes.Monthly) {
            MonthlyScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                topBarActions = {
                    TopNavigationActions(
                        currentRoute = Routes.Monthly,
                        onNavigate = { route -> navController.navigate(route) },
                    )
                }
            )
        }
        composable(Routes.MonthlyGantt) {
            MonthlyGanttScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                topBarActions = {
                    TopNavigationActions(
                        currentRoute = Routes.MonthlyGantt,
                        onNavigate = { route -> navController.navigate(route) },
                    )
                }
            )
        }
        composable(Routes.Milestones) {
            MilestoneManagerScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                topBarActions = {
                    TopNavigationActions(
                        currentRoute = Routes.Milestones,
                        onNavigate = { route -> navController.navigate(route) },
                    )
                }
            )
        }
        composable(Routes.Daily) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("今日") },
                        navigationIcon = { TopBarNavigationIcon(onBack = null) },
                        actions = {
                            TopNavigationActions(
                                currentRoute = Routes.Daily,
                                onNavigate = { route -> navController.navigate(route) },
                            )
                        }
                    )
                }
            ) { inner ->
                DailyScreen(
                    viewModel = viewModel,
                    modifier = modifier.padding(inner),
                    onNavigateRoles = { navController.navigate(Routes.Roles) },
                    onNavigateWeekly = { navController.navigate(Routes.Weekly) },
                    onNavigateMonthly = { navController.navigate(Routes.Monthly) },
                )
            }
        }
        composable(Routes.Review) { PlaceholderScreen(title = "ふりかえりレポート") }
        composable(Routes.Roles) {
            RolesScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                topBarActions = {
                    TopNavigationActions(
                        currentRoute = Routes.Roles,
                        onNavigate = { route -> navController.navigate(route) },
                    )
                }
            )
        }
        composable("quadrant/{id}") { backStackEntry ->
            val id = backStackEntry.arguments?.getString("id")?.toIntOrNull() ?: 1
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Quadrant $id") },
                        navigationIcon = { TopBarNavigationIcon(onBack = { navController.popBackStack() }) },
                    )
                }
            ) { inner ->
                com.motarikegi.goalswipe.ui.QuadrantListScreen(viewModel = viewModel, quadrant = id, modifier = modifier.padding(inner))
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = { TopBarNavigationIcon(onBack = null) },
            )
        }
    ) { inner ->
        Spacer(modifier = Modifier.padding(inner).size(0.dp))
        Text(text = "$title（準備中）", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier)
    }
}
