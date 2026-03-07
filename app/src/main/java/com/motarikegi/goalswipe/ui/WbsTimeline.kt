package com.motarikegi.goalswipe.ui

import com.motarikegi.goalswipe.data.entity.TaskEntity
import kotlin.math.max
import kotlin.math.min

data class TimelineSpan(
    val startFraction: Float,
    val endFraction: Float,
)

data class MilestoneProgress(
    val totalCount: Int,
    val completedCount: Int,
    val ratio: Float,
)

data class MilestoneWindow(
    val startMillis: Long,
    val endMillis: Long,
)

private const val MIN_VISIBLE_FRACTION = 0.01f
private const val FULL_FRACTION = 1.0f

fun computeTimelineSpan(
    startMillis: Long,
    endMillis: Long,
    monthStartMillis: Long,
    monthEndMillis: Long,
): TimelineSpan? {
    if (monthEndMillis <= monthStartMillis) return null
    if (startMillis > endMillis) return null

    val clampedStart = max(startMillis, monthStartMillis)
    val clampedEnd = min(endMillis, monthEndMillis)
    if (clampedEnd < monthStartMillis || clampedStart > monthEndMillis) return null
    if (clampedStart > clampedEnd) return null

    val total = (monthEndMillis - monthStartMillis).toFloat()
    if (total <= 0f) return null

    val rawStart = ((clampedStart - monthStartMillis) / total).coerceIn(0f, FULL_FRACTION)
    val rawEnd = ((clampedEnd - monthStartMillis) / total).coerceIn(0f, FULL_FRACTION)

    val adjustedEnd = max(rawEnd, (rawStart + MIN_VISIBLE_FRACTION).coerceAtMost(FULL_FRACTION))
    return TimelineSpan(startFraction = rawStart, endFraction = adjustedEnd)
}

fun calculateMilestoneProgress(tasks: List<TaskEntity>): MilestoneProgress {
    val total = tasks.size
    if (total == 0) return MilestoneProgress(totalCount = 0, completedCount = 0, ratio = 0f)

    val completed = tasks.count { it.isCompleted }
    return MilestoneProgress(
        totalCount = total,
        completedCount = completed,
        ratio = (completed.toFloat() / total.toFloat()).coerceIn(0f, FULL_FRACTION),
    )
}

fun calculateMilestoneWindow(
    tasks: List<TaskEntity>,
    milestoneDueDate: Long?,
): MilestoneWindow? {
    val dates = mutableListOf<Long>()
    tasks.forEach { task ->
        task.start?.let { dates.add(it) }
        task.dueDate?.let { dates.add(it) }
    }
    milestoneDueDate?.let { dates.add(it) }
    if (dates.isEmpty()) return null

    return MilestoneWindow(
        startMillis = dates.minOrNull()!!,
        endMillis = dates.maxOrNull()!!,
    )
}
