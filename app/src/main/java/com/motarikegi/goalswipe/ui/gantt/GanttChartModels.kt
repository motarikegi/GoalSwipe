package com.motarikegi.goalswipe.ui.gantt

import kotlin.math.max
import kotlin.math.min

data class GanttTaskInput(
    val id: Long,
    val title: String,
    val startAt: Long?,
    val endAt: Long?,
)

data class TaskGanttBar(
    val id: Long,
    val title: String,
    val startDayIndex: Int,
    val spanDays: Int,
)

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

fun buildGanttBars(
    tasks: List<GanttTaskInput>,
    monthStart: Long,
    monthEndExclusive: Long,
): List<TaskGanttBar> {
    if (monthEndExclusive <= monthStart) return emptyList()
    val totalDays = max(1, ((monthEndExclusive - monthStart) / DAY_MILLIS).toInt())

    return tasks.mapNotNull { task ->
        val rawStart = task.startAt ?: task.endAt ?: return@mapNotNull null
        val rawEnd = task.endAt ?: task.startAt ?: return@mapNotNull null
        val normalizedStart = min(rawStart, rawEnd)
        val normalizedEnd = max(rawStart, rawEnd)

        if (normalizedEnd < monthStart || normalizedStart >= monthEndExclusive) return@mapNotNull null

        val clampedStart = max(normalizedStart, monthStart)
        val clampedEnd = min(normalizedEnd, monthEndExclusive - 1)
        val startIndex = ((clampedStart - monthStart) / DAY_MILLIS).toInt().coerceIn(0, totalDays - 1)
        val endIndex = ((clampedEnd - monthStart) / DAY_MILLIS).toInt().coerceIn(0, totalDays - 1)

        TaskGanttBar(
            id = task.id,
            title = task.title,
            startDayIndex = startIndex,
            spanDays = (endIndex - startIndex + 1).coerceAtLeast(1),
        )
    }.sortedWith(compareBy<TaskGanttBar> { it.startDayIndex }.thenBy { it.title })
}
