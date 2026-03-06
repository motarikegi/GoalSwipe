package com.motarikegi.goalswipe.ui.gantt

import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthlyGanttChartTest {

    @Test
    fun buildMonthlyGanttBars_normalCase_usesTaskRange() {
        val monthStart = 0L
        val monthEnd = DAY * 31
        val milestone = MonthlyMilestoneEntity(
            id = 1,
            monthlyPlanId = 1,
            goalId = 10,
            roleId = null,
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
            tasksByGoalId = mapOf(10L to listOf(task)),
            monthStart = monthStart,
            monthEndExclusive = monthEnd,
        )

        assertEquals(1, result.size)
        assertEquals(2, result[0].startDayIndex)
        assertEquals(4, result[0].daySpan)
    }

    @Test
    fun buildMonthlyGanttBars_abnormalCase_invalidMonthRange_returnsEmpty() {
        val result = buildMonthlyGanttBars(
            milestones = emptyList(),
            tasksByGoalId = emptyMap(),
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
            tasksByGoalId = mapOf(11L to listOf(task)),
            monthStart = monthStart,
            monthEndExclusive = monthEnd,
        )

        assertEquals(1, result.size)
        assertEquals(0, result[0].startDayIndex)
        assertEquals(3, result[0].daySpan)
    }

    companion object {
        private const val DAY = 24L * 60L * 60L * 1000L
    }
}
