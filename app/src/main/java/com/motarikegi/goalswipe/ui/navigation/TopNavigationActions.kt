package com.motarikegi.goalswipe.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun RowScope.TopNavigationActions(
    currentRoute: String,
    onNavigate: (String) -> Unit,
) {
    val actions = buildTopNavActions(currentRoute = currentRoute)
    val inlineActions = listOf(Routes.Home, Routes.Daily)
        .mapNotNull { preferredRoute -> actions.firstOrNull { it.route == preferredRoute } }
    val overflowActions = actions.filter { action ->
        action.route !in inlineActions.map { it.route } && action.route != currentRoute
    }

    inlineActions.forEach { action ->
        val enabled = action.route != currentRoute
        TextButton(
            onClick = { if (enabled) onNavigate(action.route) },
            enabled = enabled
        ) {
            Text(action.label)
        }
    }

    if (overflowActions.isNotEmpty()) {
        var expanded by remember { mutableStateOf(false) }
        Box {
            IconButton(onClick = { expanded = true }) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "メニュー",
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                overflowActions.forEach { action ->
                    DropdownMenuItem(
                        text = { Text(action.label) },
                        onClick = {
                            expanded = false
                            if (action.route != currentRoute) {
                                onNavigate(action.route)
                            }
                        }
                    )
                }
            }
        }
    }
}
