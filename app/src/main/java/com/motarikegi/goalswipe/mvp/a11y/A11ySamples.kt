package com.motarikegi.goalswipe.mvp.a11y

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import com.motarikegi.goalswipe.ui.theme.AppTheme

@Composable
fun AccessibleCard(
    title: String,
    body: String,
    roleColor: Color,
    traversal: Float = 0f,
) {
    Card(
        modifier = Modifier
            .semantics { traversalIndex = traversal; heading() }
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(14.dp).background(roleColor).semantics { })
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.height(6.dp))
            Text(body, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun FocusOrderedButtons() {
    val first = FocusRequester(); val second = FocusRequester(); val third = FocusRequester()
    Row(Modifier.fillMaxWidth()) {
        Button(onClick = {}, modifier = Modifier
            .focusRequester(first)
            .focusProperties { next = second }) { Text("1") }
        Spacer(Modifier.width(8.dp))
        Button(onClick = {}, modifier = Modifier
            .focusRequester(second)
            .focusProperties { previous = first; next = third }) { Text("2") }
        Spacer(Modifier.width(8.dp))
        Button(onClick = {}, modifier = Modifier
            .focusRequester(third)
            .focusProperties { previous = second }) { Text("3") }
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewA11y() {
    AppTheme() {
        Column(Modifier.padding(16.dp)) {
            AccessibleCard(title = "Weekly Guideline", body = "Focus on Deep Work 2h/day", roleColor = Color(0xFF224488), traversal = 0f)
            Spacer(Modifier.height(12.dp))
            FocusOrderedButtons()
        }
    }
}
