package com.motarikegi.goalswipe.ui.gantt

import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthlyGanttChartTest {

    @Test
    fun buildMonthlyGanttBars_normalCase_includesMilestoneAndTaskRows() {
        val monthStart = 0L
        val monthEnd = DAY * 31
        val milestone = MonthlyMilestoneEntity(
            id = 1,
            monthlyPlanId = 1,
            goalId = 10,
            roleId = null,
            startDate = null,
            title = "実装",
            dueDate = DAY * 20,
        )
        val task = TaskEntity(
            id = 1,
            goalId = 10,
            title = "開発",
            start = DAY * 2,
            dueDate = DAY * 5,
        )

        val result = buildMonthlyGanttBars(
            milestones = listOf(milestone),
            tasksByMilestoneId = mapOf(1L to listOf(task)),
            monthStart = monthStart,
            monthEndExclusive = monthEnd,
        )

        assertEquals(2, result.size)
        assertEquals(GanttRowType.MILESTONE, result[0].rowType)
        assertEquals(1L, result[0].milestoneId)
        assertEquals(2, result[0].startDayIndex)
        assertEquals(4, result[0].daySpan)
        assertEquals(1, result[0].taskCount)

        assertEquals(GanttRowType.TASK, result[1].rowType)
        assertEquals(1L, result[1].taskId)
        assertEquals("開発", result[1].label)
    }

    @Test
    fun buildMonthlyGanttBars_abnormalCase_invalidMonthRange_returnsEmpty() {
        val result = buildMonthlyGanttBars(
            milestones = emptyList(),
            tasksByMilestoneId = emptyMap(),
            monthStart = DAY * 10,
            monthEndExclusive = DAY * 10,
        )

        assertTrue("monthEnd<=monthStart は空配列", result.isEmpty())
    }

    @Test
    fun buildMonthlyGanttBars_boundaryCase_clampsOutOfMonthRange() {
        val monthStart = DAY * 30
        val monthEnd = DAY * 33
        val milestone = MonthlyMilestoneEntity(
            id = 1,
            monthlyPlanId = 1,
            goalId = 11,
            roleId = null,
            startDate = null,
            title = "検証",
            dueDate = null,
        )
        val task = TaskEntity(
            id = 2,
            goalId = 11,
            title = "テスト",
            start = DAY * 20,
            dueDate = DAY * 40,
        )

        val result = buildMonthlyGanttBars(
            milestones = listOf(milestone),
            tasksByMilestoneId = mapOf(1L to listOf(task)),
            monthStart = monthStart,
            monthEndExclusive = monthEnd,
        )

        assertEquals(2, result.size)
        assertEquals(0, result[0].startDayIndex)
        assertEquals(3, result[0].daySpan)
        assertEquals(0, result[1].startDayIndex)
        assertEquals(3, result[1].daySpan)
    }

    @Test
    fun buildMonthlyGanttBars_sortsByMilestoneStartThenLabel() {
        val monthStart = 0L
        val monthEnd = DAY * 31
        val first = MonthlyMilestoneEntity(
            id = 1,
            monthlyPlanId = 1,
            goalId = 1,
            roleId = null,
            startDate = null,
            title = "B",
            dueDate = null,
        )
        val second = MonthlyMilestoneEntity(
            id = 2,
            monthlyPlanId = 1,
            goalId = 2,
            roleId = null,
            startDate = null,
            title = "A",
            dueDate = null,
        )

        val result = buildMonthlyGanttBars(
            milestones = listOf(first, second),
            tasksByMilestoneId = mapOf(
                1L to listOf(TaskEntity(id = 11, goalId = 1, title = "t1", start = DAY * 5, dueDate = DAY * 6)),
                2L to listOf(TaskEntity(id = 12, goalId = 2, title = "t2", start = DAY * 5, dueDate = DAY * 7)),
            ),
            monthStart = monthStart,
            monthEndExclusive = monthEnd,
        )

        val milestoneRows = result.filter { it.rowType == GanttRowType.MILESTONE }
        assertEquals(2, milestoneRows.size)
        assertEquals("A", milestoneRows[0].label)
        assertEquals("B", milestoneRows[1].label)
    }

    companion object {
        private const val DAY = 24L * 60L * 60L * 1000L
    }
}

