@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.mvp.ui.wireframes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

// --------- Data (UI-only DTOs for wireframe) ----------

data class RoleUi(val id: Long, val name: String, val color: Color)
data class TaskUi(
    val id: Long,
    val title: String,
    val estimateMin: Int = 30,
    val role: RoleUi,
)

data class QuadrantCardDataUi(
    val title: String,
    val count: Int,
    val totalEstimateMin: Int,
    val topItemTitle: String?,
    val roleColorWeights: List<Pair<Color, Float>>, // 0..1 weights, stacked bar
)

// --------- Quadrant Dashboard ----------

@Composable
fun QuadrantCard(data: QuadrantCardDataUi, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(data.title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssistChip(onClick = {}, label = { Text("件数 ${data.count}") })
                Spacer(Modifier.width(8.dp))
                AssistChip(onClick = {}, label = { Text("見積 ${data.totalEstimateMin}m") })
            }
            if (!data.topItemTitle.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text("Top: ${data.topItemTitle}", maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            RoleColorBar(data.roleColorWeights, Modifier.fillMaxWidth().height(8.dp))
        }
    }
}

@Composable
fun RoleColorBar(weights: List<Pair<Color, Float>>, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        var x = 0f
        val total = weights.sumOf { it.second.toDouble() }.toFloat().takeIf { it > 0f } ?: 1f
        weights.forEach { (color, w) ->
            val width = size.width * (w / total)
            drawRect(color = color, topLeft = Offset(x, 0f), size = androidx.compose.ui.geometry.Size(width, size.height))
            x += width
        }
    }
}

@Composable
fun QuadrantDashboardGrid(q1: QuadrantCardDataUi, q2: QuadrantCardDataUi, q3: QuadrantCardDataUi, q4: QuadrantCardDataUi) {
    Column(Modifier.fillMaxWidth().padding(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuadrantCard(q1, Modifier.weight(1f))
            QuadrantCard(q2, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuadrantCard(q3, Modifier.weight(1f))
            QuadrantCard(q4, Modifier.weight(1f))
        }
    }
}

// --------- Weekly pinned guideline with buttons ----------

@Composable
fun WeeklyPinnedGuidelineCard(themes: List<String>, onAllocate: () -> Unit, onSummarize: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(8.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text("今週のフォーカス", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            if (themes.isEmpty()) {
                Text("未設定", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                themes.take(5).forEach { t -> Text("・$t", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onAllocate) { Text("フォーカスから配分") }
                OutlinedButton(onClick = onSummarize) { Text("生活領域から要約") }
            }
        }
    }
}

// --------- Daily schedule with role chips and simple drag-to-block wireframe ----------

@Composable
fun DailyScheduleList(tasks: List<TaskUi>, onTimeBlock: (taskId: Long, startOffsetMin: Int) -> Unit = { _, _ -> }) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(tasks, key = { it.id }) { t ->
            DailyScheduleRow(task = t, onTimeBlock = onTimeBlock)
            Divider()
        }
    }
}

@Composable
private fun DailyScheduleRow(task: TaskUi, onTimeBlock: (Long, Int) -> Unit) {
    var dragX by remember { mutableStateOf(0f) }
    val barWidthPx = 240f // wireframe width in px-equivalent
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoleChip(task.role)
            Spacer(Modifier.width(8.dp))
            Text(task.title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            AssistChip(onClick = {}, label = { Text("${task.estimateMin}m") })
        }
        Spacer(Modifier.height(6.dp))
        // draggable block bar (wireframe)
        Box(Modifier.fillMaxWidth().height(32.dp)) {
            Box(
                Modifier
                    .width(260.dp)
                    .height(8.dp)
                    .align(Alignment.CenterStart)
                    .background(Color(0xFFE0E0E0))
            )
            Box(
                Modifier
                    .offset { IntOffset(dragX.roundToInt(), 0) }
                    .size(width = 64.dp, height = 24.dp)
                    .background(task.role.color.copy(alpha = 0.35f))
                    .pointerInput(task.id) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            dragX = (dragX + dragAmount.x).coerceIn(0f, barWidthPx)
                        }
                    }
            )
        }
    }
    // on drag end → translate offset to minute-of-day (wireframe: 1px=1min)
    LaunchedEffect(dragX) {
        onTimeBlock(task.id, dragX.toInt())
    }
}

@Composable
private fun RoleChip(role: RoleUi) {
    AssistChip(
        onClick = {},
        label = { Text(role.name) },
        leadingIcon = {
            Spacer(
                Modifier
                    .size(10.dp)
                    .background(role.color)
            )
        }
    )
}

// --------- Previews ----------

@Preview(showBackground = true)
@Composable
private fun PreviewQuadrantDashboardGrid() {
    val r1 = Color(0xFFEF5350); val r2 = Color(0xFF66BB6A); val r3 = Color(0xFF42A5F5)
    QuadrantDashboardGrid(
        q1 = QuadrantCardDataUi("第Ⅰ(緊急×重要)", 3, 180, "契約締結", listOf(r1 to 0.6f, r2 to 0.3f, r3 to 0.1f)),
        q2 = QuadrantCardDataUi("第Ⅱ(重要)", 7, 420, "資料作成", listOf(r2 to 0.7f, r1 to 0.2f, r3 to 0.1f)),
        q3 = QuadrantCardDataUi("第Ⅲ(緊急)", 4, 90, "電話対応", listOf(r3 to 0.6f, r1 to 0.4f)),
        q4 = QuadrantCardDataUi("第Ⅳ(その他)", 2, 30, "雑務", listOf(r3 to 1.0f))
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewWeeklyPinnedGuidelineCard() {
    WeeklyPinnedGuidelineCard(
        themes = listOf("深い作業を1日2時間", "家族時間の質向上", "学習の継続"),
        onAllocate = {}, onSummarize = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewDailyScheduleList() {
    val roles = listOf(
        RoleUi(1, "開発", Color(0xFF42A5F5)),
        RoleUi(2, "家族", Color(0xFF66BB6A)),
    )
    val tasks = listOf(
        TaskUi(1, "API仕様レビュー", 45, roles[0]),
        TaskUi(2, "買い出し", 30, roles[1]),
        TaskUi(3, "設計ドキュメント草案", 90, roles[0]),
    )
    DailyScheduleList(tasks)
}


