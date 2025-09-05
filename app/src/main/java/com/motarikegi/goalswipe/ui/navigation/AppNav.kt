@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import com.motarikegi.goalswipe.ui.RolesScreen
import com.motarikegi.goalswipe.ui.WeeklyBoardScreen

object Routes {
    const val Setup = "setup"
    const val Weekly = "weekly"
    const val Daily = "daily"
    const val Review = "review"
    const val Roles = "roles"
}

@Composable
fun AppNav(viewModel: TaskViewModel, modifier: Modifier = Modifier, startDestination: String = Routes.Daily) {
    val navController: NavHostController = rememberNavController()
    NavHost(navController = navController, startDestination = startDestination, modifier = modifier) {
        composable(Routes.Setup) { PlaceholderScreen(title = "セットアップ") }
        composable(Routes.Weekly) { WeeklyBoardScreen(viewModel = viewModel, onBack = { navController.popBackStack() }) }
        composable(Routes.Daily) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Today", color = Color.Black) },
                        actions = {
                            androidx.compose.material3.TextButton(onClick = { navController.navigate(Routes.Weekly) }) { Text("Weekly", color = Color.Black) }
                            androidx.compose.material3.TextButton(onClick = { navController.navigate(Routes.Roles) }) { Text("Roles", color = Color.Black) }
                        }
                    )
                }
            ) { inner ->
                DailyScreen(
                    viewModel = viewModel,
                    modifier = modifier.padding(inner)
                )
            }
        }
        composable(Routes.Review) { PlaceholderScreen(title = "ふりかえりレポート") }
        composable(Routes.Roles) { RolesScreen(viewModel = viewModel, onBack = { navController.popBackStack() }) }
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Scaffold(topBar = { TopAppBar(title = { Text(title, color = Color.Black) }) }) {
        Text(text = "$title（準備中）", style = MaterialTheme.typography.titleMedium, color = Color.DarkGray, modifier = Modifier)
    }
}
