package com.motarikegi.goalswipe.ui.gantt

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

@Composable
fun GanttChartCard(
    heading: String,
    tasks: List<GanttTaskInput>,
    windowStart: Long,
    windowEndExclusive: Long,
    modifier: Modifier = Modifier,
) {
    var selectedScale by rememberSaveable { mutableStateOf(GanttScale.Day) }
    val unitWidth = when (selectedScale) {
        GanttScale.Day -> 18.dp
        GanttScale.Week -> 28.dp
        GanttScale.Month -> 36.dp
    }
    val scrollState = rememberScrollState()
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
    val scaledBars = remember(bars, selectedScale) {
        scaleGanttBars(
            bars = bars,
            scale = selectedScale,
            windowStart = windowStart,
        )
    }
    val totalDays = remember(windowStart, windowEndExclusive) {
        (((windowEndExclusive - windowStart) / DAY_MILLIS).toInt()).coerceAtLeast(1)
    }
    val totalUnits = remember(totalDays, selectedScale) {
        calculateScaleUnitCount(
            totalDays = totalDays,
            scale = selectedScale,
            windowStart = windowStart,
        )
    }

    Card(modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(heading, style = MaterialTheme.typography.titleSmall)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
            ) {
                GanttScale.entries.forEach { scale ->
                    FilterChip(
                        selected = selectedScale == scale,
                        onClick = { selectedScale = scale },
                        label = { Text(scale.label) },
                    )
                }
            }
            if (scaledBars.isEmpty()) {
                Text("表示できる期間データがありません", color = MaterialTheme.colorScheme.onSurfaceVariant)
                return@Column
            }
            Column(Modifier.horizontalScroll(scrollState)) {
                scaledBars.forEach { bar ->
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Text(bar.title, style = MaterialTheme.typography.bodySmall)
                        Row {
                            Spacer(Modifier.width(unitWidth * bar.startUnitIndex))
                            LinearProgressIndicator(
                                progress = { 1f },
                                modifier = Modifier.width(unitWidth * bar.spanUnits),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = Color.Transparent,
                            )
                        }
                    }
                }
                Text(
                    "表示範囲: ${formatDate(windowStart)} - ${formatDate(windowEndExclusive - 1)}（${totalDays}日 / ${selectedScale.label}表示:${totalUnits}）",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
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
