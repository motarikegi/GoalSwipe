package com.motarikegi.goalswipe.ui

import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity

data class TimelineSpan(
    val startFraction: Float,
    val endFraction: Float,
)

data class MilestoneProgress(
    val completedCount: Int,
    val totalCount: Int,
    val progress: Float,
)

private const val MIN_SPAN_FRACTION = 0.02f

fun computeTimelineSpan(
    startMillis: Long,
    endMillis: Long,
    monthStartMillis: Long,
    monthEndMillis: Long,
): TimelineSpan? {
    if (startMillis > endMillis || monthStartMillis >= monthEndMillis) return null

    val clampedStart = maxOf(startMillis, monthStartMillis)
    val clampedEnd = minOf(endMillis, monthEndMillis)
    if (clampedStart > clampedEnd) return null

    val monthRange = (monthEndMillis - monthStartMillis).toFloat()
    if (monthRange <= 0f) return null

    val rawStart = ((clampedStart - monthStartMillis) / monthRange).coerceIn(0f, 1f)
    val rawEnd = ((clampedEnd - monthStartMillis) / monthRange).coerceIn(0f, 1f)

    if (rawEnd < rawStart) return null

    val normalizedEnd = if ((rawEnd - rawStart) < MIN_SPAN_FRACTION) {
        (rawStart + MIN_SPAN_FRACTION).coerceAtMost(1f)
    } else {
        rawEnd
    }

    return TimelineSpan(startFraction = rawStart, endFraction = normalizedEnd)
}

fun calculateMilestoneProgress(tasks: List<TaskEntity>): MilestoneProgress {
    if (tasks.isEmpty()) return MilestoneProgress(0, 0, 0f)

    val completed = tasks.count { it.isCompleted }
    val total = tasks.size
    return MilestoneProgress(
        completedCount = completed,
        totalCount = total,
        progress = (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f),
    )
}

fun calculateMilestoneWindow(
    milestone: MonthlyMilestoneEntity,
    tasks: List<TaskEntity>,
): Pair<Long, Long>? {
    val startCandidates = tasks.mapNotNull { it.start }
    val dueCandidates = tasks.mapNotNull { it.dueDate }

    val starts = if (startCandidates.isEmpty()) dueCandidates else startCandidates
    val ends = buildList {
        addAll(dueCandidates)
        milestone.dueDate?.let(::add)
    }

    if (starts.isEmpty() || ends.isEmpty()) return null

    val start = starts.minOrNull() ?: return null
    val end = ends.maxOrNull() ?: return null
    if (start > end) return null

    return start to end
}
