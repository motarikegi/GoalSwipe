package com.motarikegi.goalswipe.ui.navigation

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun RowScope.TopNavigationActions(
    currentRoute: String,
    onNavigate: (String) -> Unit,
) {
    buildTopNavActions(currentRoute = currentRoute).forEach { action ->
        TextButton(onClick = { onNavigate(action.route) }) {
            Text(action.label)
        }
    }
}
