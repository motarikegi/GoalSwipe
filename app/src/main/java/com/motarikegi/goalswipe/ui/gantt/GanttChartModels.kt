package com.motarikegi.goalswipe.ui.gantt

import kotlin.math.max
import kotlin.math.min

data class GanttTaskInput(
    val id: Long,
    val title: String,
    val startAt: Long?,
    val endAt: Long?,
)

data class GanttBar(
    val id: Long,
    val title: String,
    val startDayIndex: Int,
    val spanDays: Int,
)

enum class GanttScale(
    val label: String,
    val unitDays: Int,
) {
    Day(label = "日", unitDays = 1),
    Week(label = "週", unitDays = 7),
    Month(label = "月", unitDays = 30),
}

data class ScaledGanttBar(
    val id: Long,
    val title: String,
    val startUnitIndex: Int,
    val spanUnits: Int,
)

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

fun buildGanttBars(
    tasks: List<GanttTaskInput>,
    monthStart: Long,
    monthEndExclusive: Long,
): List<GanttBar> {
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

        GanttBar(
            id = task.id,
            title = task.title,
            startDayIndex = startIndex,
            spanDays = (endIndex - startIndex + 1).coerceAtLeast(1),
        )
    }.sortedWith(compareBy<GanttBar> { it.startDayIndex }.thenBy { it.title })
}

fun filterGanttTasksInRange(
    tasks: List<GanttTaskInput>,
    rangeStart: Long,
    rangeEndExclusive: Long,
): List<GanttTaskInput> {
    if (rangeEndExclusive <= rangeStart) return emptyList()

    return tasks.filter { task ->
        val start = task.startAt ?: task.endAt ?: return@filter false
        val end = task.endAt ?: task.startAt ?: return@filter false
        val normalizedStart = min(start, end)
        val normalizedEnd = max(start, end)
        normalizedEnd >= rangeStart && normalizedStart < rangeEndExclusive
    }
}

fun scaleGanttBars(
    bars: List<GanttBar>,
    scale: GanttScale,
): List<ScaledGanttBar> {
    return bars.map { bar ->
        val startUnit = bar.startDayIndex / scale.unitDays
        val endDayIndex = bar.startDayIndex + bar.spanDays - 1
        val endUnit = endDayIndex / scale.unitDays
        ScaledGanttBar(
            id = bar.id,
            title = bar.title,
            startUnitIndex = startUnit,
            spanUnits = (endUnit - startUnit + 1).coerceAtLeast(1),
        )
    }
}

fun calculateScaleUnitCount(
    totalDays: Int,
    scale: GanttScale,
): Int {
    if (totalDays <= 0) return 1
    return ((totalDays + scale.unitDays - 1) / scale.unitDays).coerceAtLeast(1)
}
