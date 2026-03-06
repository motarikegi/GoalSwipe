package com.motarikegi.goalswipe.ui.gantt

import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import kotlin.math.max

private const val DAY_MILLIS: Long = 24L * 60L * 60L * 1000L

data class GanttBar(
    val label: String,
    val startDayIndex: Int,
    val daySpan: Int,
)

fun buildMonthlyGanttBars(
    milestones: List<MonthlyMilestoneEntity>,
    tasksByGoalId: Map<Long, List<TaskEntity>>,
    monthStart: Long,
    monthEndExclusive: Long,
): List<GanttBar> {
    if (monthEndExclusive <= monthStart) return emptyList()

    val totalDays = ((monthEndExclusive - monthStart) / DAY_MILLIS).toInt().coerceAtLeast(1)

    return milestones.mapNotNull { milestone ->
        val linkedTasks = milestone.goalId?.let { tasksByGoalId[it].orEmpty() }.orEmpty()
        val startAt = linkedTasks.mapNotNull { it.start }.minOrNull() ?: milestone.dueDate
        val endAt = linkedTasks.mapNotNull { it.dueDate ?: it.end }.maxOrNull() ?: milestone.dueDate

        if (startAt == null || endAt == null) {
            return@mapNotNull null
        }

        val clampedStart = startAt.coerceIn(monthStart, monthEndExclusive - 1)
        val clampedEnd = endAt.coerceIn(monthStart, monthEndExclusive - 1)
        val normalizedStart = minOf(clampedStart, clampedEnd)
        val normalizedEnd = max(clampedStart, clampedEnd)

        val startIndex = ((normalizedStart - monthStart) / DAY_MILLIS).toInt().coerceIn(0, totalDays - 1)
        val endIndex = ((normalizedEnd - monthStart) / DAY_MILLIS).toInt().coerceIn(0, totalDays - 1)
        val span = (endIndex - startIndex + 1).coerceAtLeast(1)

        GanttBar(
            label = milestone.title,
            startDayIndex = startIndex,
            daySpan = span,
        )
    }
}

