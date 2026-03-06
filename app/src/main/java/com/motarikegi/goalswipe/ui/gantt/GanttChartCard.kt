package com.motarikegi.goalswipe.ui.gantt

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
private const val DEFAULT_COLLAPSED_ROWS = 10

@Composable
fun GanttChartCard(
    heading: String,
    tasks: List<GanttTaskInput>,
    windowStart: Long,
    windowEndExclusive: Long,
    collapsedRows: Int = DEFAULT_COLLAPSED_ROWS,
    modifier: Modifier = Modifier,
) {
    val dayWidth = 18.dp
    val labelWidth = 144.dp
    val horizontalScrollState = rememberScrollState()
    val verticalScrollState = rememberScrollState()
    var expanded by remember(windowStart, windowEndExclusive, tasks.size) { mutableStateOf(false) }
    val visibleTasks = remember(tasks, windowStart, windowEndExclusive) {
        filterGanttTasksInRange(tasks, windowStart, windowEndExclusive)
    }
    val bars = remember(visibleTasks, windowStart, windowEndExclusive) {
        buildGanttBars(
            tasks = visibleTasks,
            monthStart = windowStart,
            monthEndExclusive = windowEndExclusive,
        )
    }
    val totalDays = remember(windowStart, windowEndExclusive) {
        (((windowEndExclusive - windowStart) / DAY_MILLIS).toInt()).coerceAtLeast(1)
    }
    val tickStep = remember(totalDays) {
        when {
            totalDays <= 10 -> 1
            totalDays <= 16 -> 2
            totalDays <= 24 -> 3
            else -> 5
        }
    }
    val normalizedCollapsedRows = collapsedRows.coerceAtLeast(1)
    val visibleBars = remember(bars, expanded, normalizedCollapsedRows) {
        if (expanded || bars.size <= normalizedCollapsedRows) bars else bars.take(normalizedCollapsedRows)
    }
    val hiddenCount = (bars.size - visibleBars.size).coerceAtLeast(0)
    val chartWidth = dayWidth * totalDays

    Card(modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(heading, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                AssistChip(onClick = {}, label = { Text("${bars.size}件") })
            }
            if (bars.isEmpty()) {
                Text("表示できる期間データがありません", color = MaterialTheme.colorScheme.onSurfaceVariant)
                return@Column
            }
            Text(
                "表示範囲: ${formatDate(windowStart)} - ${formatDate(windowEndExclusive - 1)}（${totalDays}日）",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(verticalScrollState)
            ) {
                Column(Modifier.horizontalScroll(horizontalScrollState)) {
                    Row(
                        modifier = Modifier.padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "タスク",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(labelWidth)
                        )
                        Row(modifier = Modifier.width(chartWidth)) {
                            for (day in 1..totalDays) {
                                Box(
                                    modifier = Modifier.width(dayWidth),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (day == 1 || day == totalDays || day % tickStep == 0) {
                                        Text(
                                            day.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    visibleBars.forEachIndexed { index, bar ->
                        val zebra = if (index % 2 == 0) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.12f)
                        } else {
                            Color.Transparent
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(zebra, RoundedCornerShape(6.dp))
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                bar.title,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .width(labelWidth)
                                    .padding(end = 8.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(chartWidth)
                                    .height(18.dp)
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                        RoundedCornerShape(4.dp)
                                    )
                            ) {
                                LinearProgressIndicator(
                                    progress = { 1f },
                                    modifier = Modifier
                                        .padding(start = dayWidth * bar.startDayIndex)
                                        .width(dayWidth * bar.spanDays)
                                        .height(18.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                    trackColor = Color.Transparent,
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
            if (hiddenCount > 0) {
                TextButton(onClick = { expanded = true }, modifier = Modifier.align(Alignment.End)) {
                    Text("さらに${hiddenCount}件表示")
                }
            } else if (expanded && bars.size > normalizedCollapsedRows) {
                TextButton(onClick = { expanded = false }, modifier = Modifier.align(Alignment.End)) {
                    Text("折りたたむ")
                }
            }
        }
    }
}

fun formatDate(millis: Long): String {
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = millis }
    val y = cal.get(java.util.Calendar.YEAR)
    val m = cal.get(java.util.Calendar.MONTH) + 1
    val d = cal.get(java.util.Calendar.DAY_OF_MONTH)
    return "%04d-%02d-%02d".format(y, m, d)
}
