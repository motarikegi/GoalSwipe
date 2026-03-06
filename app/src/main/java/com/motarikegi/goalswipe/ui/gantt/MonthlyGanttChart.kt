package com.motarikegi.goalswipe.ui.gantt

import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import kotlin.math.max

private const val DAY_MILLIS: Long = 24L * 60L * 60L * 1000L

enum class GanttRowType {
    MILESTONE,
    TASK,
}

data class GanttRow(
    val rowId: String,
    val milestoneId: Long,
    val taskId: Long?,
    val label: String,
    val startDayIndex: Int,
    val daySpan: Int,
    val rowType: GanttRowType,
    val taskCount: Int = 0,
)

fun buildMonthlyGanttBars(
    milestones: List<MonthlyMilestoneEntity>,
    tasksByMilestoneId: Map<Long, List<TaskEntity>>,
    monthStart: Long,
    monthEndExclusive: Long,
): List<GanttRow> {
    if (monthEndExclusive <= monthStart) return emptyList()

    val totalDays = ((monthEndExclusive - monthStart) / DAY_MILLIS).toInt().coerceAtLeast(1)
    val groups = milestones.mapNotNull { milestone ->
        val linkedTasks = tasksByMilestoneId[milestone.id].orEmpty()
        val taskRows = linkedTasks.mapNotNull { task ->
            val taskRange = taskRange(task, milestone.dueDate) ?: return@mapNotNull null
            val dayRange = toDayRange(taskRange.first, taskRange.second, monthStart, monthEndExclusive, totalDays)
                ?: return@mapNotNull null
            GanttRow(
                rowId = "task-${milestone.id}-${task.id}",
                milestoneId = milestone.id,
                taskId = task.id,
                label = task.title,
                startDayIndex = dayRange.first,
                daySpan = dayRange.second,
                rowType = GanttRowType.TASK,
            )
        }.sortedWith(compareBy<GanttRow> { it.startDayIndex }.thenBy { it.label })

        val taskRanges = linkedTasks.mapNotNull { taskRange(it, milestone.dueDate) }
        val startAt = taskRanges.minOfOrNull { it.first } ?: milestone.dueDate
        val endAt = taskRanges.maxOfOrNull { it.second } ?: milestone.dueDate

        val milestoneRow = if (startAt != null && endAt != null) {
            val dayRange = toDayRange(startAt, endAt, monthStart, monthEndExclusive, totalDays)
                ?: return@mapNotNull null
            GanttRow(
                rowId = "milestone-${milestone.id}",
                milestoneId = milestone.id,
                taskId = null,
                label = milestone.title,
                startDayIndex = dayRange.first,
                daySpan = dayRange.second,
                rowType = GanttRowType.MILESTONE,
                taskCount = linkedTasks.size,
            )
        } else {
            null
        }

        val sortStart = milestoneRow?.startDayIndex ?: taskRows.minOfOrNull { it.startDayIndex } ?: return@mapNotNull null
        GanttGroup(
            sortStart = sortStart,
            title = milestone.title,
            milestoneRow = milestoneRow,
            taskRows = taskRows,
        )
    }.sortedWith(compareBy<GanttGroup> { it.sortStart }.thenBy { it.title })

    return buildList {
        groups.forEach { group ->
            group.milestoneRow?.let(::add)
            addAll(group.taskRows)
        }
    }
}

private data class GanttGroup(
    val sortStart: Int,
    val title: String,
    val milestoneRow: GanttRow?,
    val taskRows: List<GanttRow>,
)

private fun taskRange(task: TaskEntity, fallbackDueDate: Long?): Pair<Long, Long>? {
    val points = listOfNotNull(task.start, task.dueDate, task.end)
    if (points.isNotEmpty()) {
        return points.minOrNull()!! to points.maxOrNull()!!
    }
    return fallbackDueDate?.let { it to it }
}

private fun toDayRange(
    startAt: Long,
    endAt: Long,
    monthStart: Long,
    monthEndExclusive: Long,
    totalDays: Int,
): Pair<Int, Int>? {
    val normalizedStart = minOf(startAt, endAt)
    val normalizedEnd = max(startAt, endAt)
    if (normalizedEnd < monthStart || normalizedStart >= monthEndExclusive) return null

    val clampedStart = normalizedStart.coerceIn(monthStart, monthEndExclusive - 1)
    val clampedEnd = normalizedEnd.coerceIn(monthStart, monthEndExclusive - 1)
    val startIndex = ((clampedStart - monthStart) / DAY_MILLIS).toInt().coerceIn(0, totalDays - 1)
    val endIndex = ((clampedEnd - monthStart) / DAY_MILLIS).toInt().coerceIn(0, totalDays - 1)
    val span = (endIndex - startIndex + 1).coerceAtLeast(1)
    return startIndex to span
}

