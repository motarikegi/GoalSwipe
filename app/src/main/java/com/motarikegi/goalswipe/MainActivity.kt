package com.motarikegi.goalswipe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.motarikegi.goalswipe.ui.theme.GoalSwipeTheme
import androidx.activity.viewModels
import com.motarikegi.goalswipe.ui.navigation.AppNav
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import androidx.lifecycle.lifecycleScope
import com.motarikegi.goalswipe.data.SeedPresets
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: TaskViewModel by viewModels { TaskViewModel.factory(this) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Temporarily disable edge-to-edge to rule out overlay issues
        setContent {
            GoalSwipeTheme(darkTheme = false, dynamicColor = false) {
                // seed presets asynchronously
                lifecycleScope.launch { SeedPresets.ensure(this@MainActivity, com.motarikegi.goalswipe.data.AppDatabase.getInstance(this@MainActivity)) }
                AppNav(viewModel = vm, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun EmptyPreview() {
    GoalSwipeTheme {}
}
