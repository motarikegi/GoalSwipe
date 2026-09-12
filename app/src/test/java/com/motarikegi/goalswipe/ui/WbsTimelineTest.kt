package com.motarikegi.goalswipe.ui

import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WbsTimelineTest {

    private val monthStart = 1000L
    private val monthEnd = 2000L

    @Test
    fun computeTimelineSpan_returnsNormalizedRange() {
        val span = computeTimelineSpan(
            startMillis = 1200L,
            endMillis = 1600L,
            monthStartMillis = monthStart,
            monthEndMillis = monthEnd,
        )

        assertNotNull(span)
        assertEquals(0.2f, span!!.startFraction, 0.0001f)
        assertEquals(0.6f, span.endFraction, 0.0001f)
    }

    @Test
    fun computeTimelineSpan_returnsNullWhenStartAfterEnd() {
        val span = computeTimelineSpan(
            startMillis = 1700L,
            endMillis = 1600L,
            monthStartMillis = monthStart,
            monthEndMillis = monthEnd,
        )

        assertNull(span)
    }

    @Test
    fun computeTimelineSpan_clampsOutOfMonthRange() {
        val span = computeTimelineSpan(
            startMillis = 0L,
            endMillis = 9999L,
            monthStartMillis = monthStart,
            monthEndMillis = monthEnd,
        )

        assertNotNull(span)
        assertEquals(0f, span!!.startFraction, 0.0001f)
        assertEquals(1f, span.endFraction, 0.0001f)
    }

    @Test
    fun calculateMilestoneProgress_countsCompletedRatio() {
        val tasks = listOf(
            task(id = 1, completed = true),
            task(id = 2, completed = false),
            task(id = 3, completed = true),
        )

        val progress = calculateMilestoneProgress(tasks)

        assertEquals(2, progress.completedCount)
        assertEquals(3, progress.totalCount)
        assertEquals(2f / 3f, progress.progress, 0.0001f)
    }

    @Test
    fun calculateMilestoneWindow_usesTaskAndMilestoneDueDates() {
        val milestone = milestone(dueDate = 1800L)
        val tasks = listOf(
            task(id = 1, start = 1100L, dueDate = 1300L),
            task(id = 2, start = 1200L, dueDate = 1700L),
        )

        val window = calculateMilestoneWindow(milestone, tasks)

        assertNotNull(window)
        assertEquals(1100L, window!!.first)
        assertEquals(1800L, window.second)
    }

    @Test
    fun calculateMilestoneWindow_returnsNullWithoutCandidates() {
        val window = calculateMilestoneWindow(
            milestone = milestone(dueDate = null),
            tasks = listOf(task(id = 1, start = null, dueDate = null)),
        )

        assertNull(window)
    }

    private fun task(
        id: Long,
        completed: Boolean = false,
        start: Long? = null,
        dueDate: Long? = null,
    ): TaskEntity = TaskEntity(
        id = id,
        goalId = 10L,
        title = "task-$id",
        isCompleted = completed,
        start = start,
        dueDate = dueDate,
    )

    private fun milestone(dueDate: Long?): MonthlyMilestoneEntity = MonthlyMilestoneEntity(
        id = 1L,
        monthlyPlanId = 1L,
        goalId = 10L,
        roleId = null,
        startDate = null,
        title = "M1",
        dueDate = dueDate,
    )
}
