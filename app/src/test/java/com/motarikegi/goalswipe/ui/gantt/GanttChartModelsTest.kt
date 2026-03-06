package com.motarikegi.goalswipe.ui.gantt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GanttChartModelsTest {

    private val day = 24L * 60L * 60L * 1000L
    private val monthStart = 1_700_000_000_000L
    private val monthEnd = monthStart + day * 30

    @Test
    fun buildGanttBars_normalRange_returnsExpectedBar() {
        val bars = buildGanttBars(
            tasks = listOf(
                GanttTaskInput(id = 1L, title = "Task A", startAt = monthStart + day * 2, endAt = monthStart + day * 4)
            ),
            monthStart = monthStart,
            monthEndExclusive = monthEnd,
        )

        assertEquals("バー件数が不正", 1, bars.size)
        assertEquals("開始日インデックスが不正", 2, bars.first().startDayIndex)
        assertEquals("日数スパンが不正", 3, bars.first().spanDays)
    }

    @Test
    fun buildGanttBars_invalidMonthRange_returnsEmpty() {
        val bars = buildGanttBars(
            tasks = listOf(
                GanttTaskInput(id = 1L, title = "Task A", startAt = monthStart, endAt = monthStart + day)
            ),
            monthStart = monthEnd,
            monthEndExclusive = monthStart,
        )

        assertTrue("不正な月範囲では空配列であるべき", bars.isEmpty())
    }

    @Test
    fun buildGanttBars_boundaryClampAndReverseInput_handlesCorrectly() {
        val bars = buildGanttBars(
            tasks = listOf(
                GanttTaskInput(
                    id = 2L,
                    title = "Task B",
                    startAt = monthStart + day * 35,
                    endAt = monthStart - day * 2,
                )
            ),
            monthStart = monthStart,
            monthEndExclusive = monthEnd,
        )

        assertEquals("バー件数が不正", 1, bars.size)
        assertEquals("開始日は月初にクランプされるべき", 0, bars.first().startDayIndex)
        assertEquals("終了日は月末にクランプされるべき", 30, bars.first().spanDays)
    }

    @Test
    fun buildGanttBars_singleDateInput_treatsAsOneDayBar() {
        val point = monthStart + day * 10
        val bars = buildGanttBars(
            tasks = listOf(
                GanttTaskInput(id = 3L, title = "Milestone", startAt = null, endAt = point)
            ),
            monthStart = monthStart,
            monthEndExclusive = monthEnd,
        )

        assertEquals("バー件数が不正", 1, bars.size)
        assertEquals("単日データの開始日インデックスが不正", 10, bars.first().startDayIndex)
        assertEquals("単日データは1日分であるべき", 1, bars.first().spanDays)
    }

    @Test
    fun filterGanttTasksInRange_normalCase_returnsOnlyOverlappingTasks() {
        val tasks = listOf(
            GanttTaskInput(id = 1L, title = "inside", startAt = monthStart + day, endAt = monthStart + day * 2),
            GanttTaskInput(id = 2L, title = "outside", startAt = monthStart - day * 4, endAt = monthStart - day * 2),
        )

        val filtered = filterGanttTasksInRange(tasks, monthStart, monthEnd)

        assertEquals("表示対象タスク件数が不正", 1, filtered.size)
        assertEquals("範囲内タスクのみ残るべき", 1L, filtered.first().id)
    }

    @Test
    fun filterGanttTasksInRange_invalidRange_returnsEmpty() {
        val filtered = filterGanttTasksInRange(
            tasks = listOf(GanttTaskInput(id = 3L, title = "any", startAt = monthStart, endAt = monthStart + day)),
            rangeStart = monthEnd,
            rangeEndExclusive = monthStart,
        )

        assertTrue("不正な表示範囲は空配列を返すべき", filtered.isEmpty())
    }

    @Test
    fun filterGanttTasksInRange_boundaryAndNullCase_handlesCorrectly() {
        val tasks = listOf(
            GanttTaskInput(id = 4L, title = "touch", startAt = monthStart - day, endAt = monthStart),
            GanttTaskInput(id = 5L, title = "null", startAt = null, endAt = null),
        )

        val filtered = filterGanttTasksInRange(tasks, monthStart, monthEnd)

        assertEquals("境界接触タスクは含まれるべき", 1, filtered.size)
        assertEquals("nullのみタスクは除外されるべき", 4L, filtered.first().id)
    }
}
