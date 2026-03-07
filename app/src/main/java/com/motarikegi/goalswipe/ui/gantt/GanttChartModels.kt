package com.motarikegi.goalswipe.ui.gantt

import kotlin.math.max
import kotlin.math.min
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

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
) {
    Day(label = "日"),
    Week(label = "週"),
    Month(label = "月"),
}

data class ScaledGanttBar(
    val id: Long,
    val title: String,
    val startUnitIndex: Int,
    val spanUnits: Int,
)

private const val WEEK_DAYS = 7
private val DEFAULT_ZONE_ID: ZoneId = ZoneId.systemDefault()

private fun toLocalDate(millis: Long, zoneId: ZoneId = DEFAULT_ZONE_ID): LocalDate {
    return Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
}

private fun dayIndexOf(targetDate: LocalDate, rangeStartDate: LocalDate): Int {
    return ChronoUnit.DAYS.between(rangeStartDate, targetDate).toInt()
}

private fun countDaysInRange(rangeStartDate: LocalDate, rangeEndExclusiveDate: LocalDate): Int {
    return ChronoUnit.DAYS.between(rangeStartDate, rangeEndExclusiveDate).toInt()
}

fun buildGanttBars(
    tasks: List<GanttTaskInput>,
    monthStart: Long,
    monthEndExclusive: Long,
): List<GanttBar> {
    if (monthEndExclusive <= monthStart) return emptyList()
    val rangeStartDate = toLocalDate(monthStart)
    val rangeEndExclusiveDate = toLocalDate(monthEndExclusive)
    val totalDays = max(1, countDaysInRange(rangeStartDate, rangeEndExclusiveDate))
    val rangeLastDate = rangeEndExclusiveDate.minusDays(1)

    return tasks.mapNotNull { task ->
        val rawStart = task.startAt ?: task.endAt ?: return@mapNotNull null
        val rawEnd = task.endAt ?: task.startAt ?: return@mapNotNull null
        val normalizedStartDate = min(rawStart, rawEnd).let(::toLocalDate)
        val normalizedEndDate = max(rawStart, rawEnd).let(::toLocalDate)

        if (normalizedEndDate.isBefore(rangeStartDate) || normalizedStartDate >= rangeEndExclusiveDate) {
            return@mapNotNull null
        }

        val clampedStartDate = maxOf(normalizedStartDate, rangeStartDate)
        val clampedEndDate = minOf(normalizedEndDate, rangeLastDate)
        val startIndex = dayIndexOf(clampedStartDate, rangeStartDate).coerceIn(0, totalDays - 1)
        val endIndex = dayIndexOf(clampedEndDate, rangeStartDate).coerceIn(0, totalDays - 1)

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
    val rangeStartDate = toLocalDate(rangeStart)
    val rangeEndExclusiveDate = toLocalDate(rangeEndExclusive)

    return tasks.filter { task ->
        val start = task.startAt ?: task.endAt ?: return@filter false
        val end = task.endAt ?: task.startAt ?: return@filter false
        val normalizedStartDate = min(start, end).let(::toLocalDate)
        val normalizedEndDate = max(start, end).let(::toLocalDate)
        normalizedEndDate >= rangeStartDate && normalizedStartDate < rangeEndExclusiveDate
    }
}

fun scaleGanttBars(
    bars: List<GanttBar>,
    scale: GanttScale,
    windowStart: Long,
): List<ScaledGanttBar> {
    val windowStartDate = toLocalDate(windowStart)
    val windowStartMonth = YearMonth.from(windowStartDate)

    return bars.map { bar ->
        val endDayIndex = bar.startDayIndex + bar.spanDays - 1
        val (startUnit, endUnit) = when (scale) {
            GanttScale.Day -> Pair(bar.startDayIndex, endDayIndex)
            GanttScale.Week -> Pair(bar.startDayIndex / WEEK_DAYS, endDayIndex / WEEK_DAYS)
            GanttScale.Month -> {
                val startDate = windowStartDate.plusDays(bar.startDayIndex.toLong())
                val endDate = windowStartDate.plusDays(endDayIndex.toLong())
                val startMonth = YearMonth.from(startDate)
                val endMonth = YearMonth.from(endDate)
                Pair(
                    ChronoUnit.MONTHS.between(windowStartMonth, startMonth).toInt(),
                    ChronoUnit.MONTHS.between(windowStartMonth, endMonth).toInt(),
                )
            }
        }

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
    windowStart: Long,
): Int {
    if (totalDays <= 0) return 1

    return when (scale) {
        GanttScale.Day -> totalDays.coerceAtLeast(1)
        GanttScale.Week -> ((totalDays + WEEK_DAYS - 1) / WEEK_DAYS).coerceAtLeast(1)
        GanttScale.Month -> {
            val windowStartDate = toLocalDate(windowStart)
            val windowStartMonth = YearMonth.from(windowStartDate)
            val rangeLastDate = windowStartDate.plusDays((totalDays - 1).toLong())
            val rangeLastMonth = YearMonth.from(rangeLastDate)
            (ChronoUnit.MONTHS.between(windowStartMonth, rangeLastMonth).toInt() + 1).coerceAtLeast(1)
        }
    }
}
