@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.motarikegi.goalswipe.ui.DailyScreen
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import androidx.compose.material3.Text
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.ui.RolesScreen
import com.motarikegi.goalswipe.ui.ValuesAndPrinciplesScreen
import com.motarikegi.goalswipe.ui.WeeklyBoardScreen
import com.motarikegi.goalswipe.ui.MonthlyScreen

object Routes {
    const val Setup = "setup"
    const val Home = "home"
    const val Weekly = "weekly"
    const val Monthly = "monthly"
    const val Daily = "daily"
    const val Review = "review"
    const val Roles = "roles"
    const val Values = "values"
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
                        actions = {
                            androidx.compose.material3.TextButton(onClick = { navController.navigate(Routes.Daily) }) { Text("今日") }
                            androidx.compose.material3.TextButton(onClick = { navController.navigate(Routes.Weekly) }) { Text("週間") }
                            androidx.compose.material3.TextButton(onClick = { navController.navigate(Routes.Monthly) }) { Text("月間") }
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
        composable(Routes.Weekly) { WeeklyBoardScreen(viewModel = viewModel, onBack = { navController.popBackStack() }) }
        composable(Routes.Monthly) { MonthlyScreen(viewModel = viewModel, onBack = { navController.popBackStack() }) }
        composable(Routes.Daily) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("今日") },
                        actions = {
                            androidx.compose.material3.TextButton(onClick = { navController.navigate(Routes.Home) }) { Text("HOME") }
                            androidx.compose.material3.TextButton(onClick = { navController.navigate(Routes.Weekly) }) { Text("週間") }
                            androidx.compose.material3.TextButton(onClick = { navController.navigate(Routes.Monthly) }) { Text("月間") }
                            androidx.compose.material3.TextButton(onClick = { navController.navigate(Routes.Roles) }) { Text("役割") }
                            androidx.compose.material3.TextButton(onClick = { navController.navigate(Routes.Values) }) { Text("価値観") }
                        }
                    )
                }
            ) { inner ->
                DailyScreen(
                    viewModel = viewModel,
                    modifier = modifier.padding(inner),
                    onNavigateRoles = { navController.navigate(Routes.Roles) },
                    onNavigateValues = { navController.navigate(Routes.Values) },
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
                onNavigateValues = { navController.navigate(Routes.Values) }
            )
        }
        composable(Routes.Values) { ValuesAndPrinciplesScreen(viewModel = viewModel, onBack = { navController.popBackStack() }) }
        composable("quadrant/{id}") { backStackEntry ->
            val id = backStackEntry.arguments?.getString("id")?.toIntOrNull() ?: 1
            Scaffold(topBar = { TopAppBar(title = { Text("Quadrant $id") }) }) { inner ->
                com.motarikegi.goalswipe.ui.QuadrantListScreen(viewModel = viewModel, quadrant = id, modifier = modifier.padding(inner))
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Scaffold(topBar = { TopAppBar(title = { Text(title) }) }) { inner ->
        Spacer(modifier = Modifier.padding(inner).size(0.dp))
        Text(text = "$title（準備中）", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier)
    }
}

