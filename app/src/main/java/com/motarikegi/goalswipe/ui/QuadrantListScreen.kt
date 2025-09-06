package com.motarikegi.goalswipe.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun QuadrantListScreen(
    viewModel: TaskViewModel,
    quadrant: Int,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val tasks by viewModel.quadrantList(quadrant).collectAsState(initial = emptyList())
    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = contentPadding) {
        items(tasks, key = { it.id }) { t ->
            ListItem(
                headlineContent = { Text(t.title, style = MaterialTheme.typography.bodyLarge, color = Color.Black) },
                supportingContent = {
                    val sub = buildString {
                        if (!t.note.isNullOrBlank()) append(t.note)
                        val due = formatDate(t.dueDate)
                        if (due != null) {
                            if (isNotEmpty()) append("  ·  ")
                            append("期限: $due")
                        }
                    }
                    if (sub.isNotBlank()) Text(sub, color = Color.DarkGray)
                },
                trailingContent = { Text(t.abc, color = Color.DarkGray) }
            )
        }
    }
}

private fun formatDate(millis: Long?): String? {
    if (millis == null) return null
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        sdf.format(java.util.Date(millis))
    } catch (_: Throwable) { null }
}
