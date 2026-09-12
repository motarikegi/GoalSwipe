package com.motarikegi.goalswipe.ui

import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MilestoneUxSelectorsTest {

    @Test
    fun `milestone goal ids and related tasks are extracted correctly`() {
        val milestones = listOf(
            MonthlyMilestoneEntity(id = 1, monthlyPlanId = 1, goalId = 10, roleId = null, startDate = null, title = "A", dueDate = null),
            MonthlyMilestoneEntity(id = 2, monthlyPlanId = 1, goalId = 20, roleId = null, startDate = null, title = "B", dueDate = null),
            MonthlyMilestoneEntity(id = 3, monthlyPlanId = 1, goalId = null, roleId = null, startDate = null, title = "C", dueDate = null),
        )
        val tasks = listOf(
            TaskEntity(id = 1, goalId = 10, title = "linked-a"),
            TaskEntity(id = 2, goalId = 20, title = "linked-b"),
            TaskEntity(id = 3, goalId = 99, title = "non-linked"),
        )

        val goalIds = milestoneGoalIds(milestones)
        val related = milestoneRelatedTasks(tasks, goalIds)

        assertEquals(setOf(10L, 20L), goalIds)
        assertEquals(listOf(1L, 2L), related.map { it.id })
    }

    @Test
    fun `today candidate tasks includes null due date and before tomorrow only`() {
        val tomorrow = 1_000L
        val tasks = listOf(
            TaskEntity(id = 1, goalId = 1, title = "no-due", dueDate = null),
            TaskEntity(id = 2, goalId = 1, title = "today", dueDate = 999L),
            TaskEntity(id = 3, goalId = 1, title = "tomorrow", dueDate = tomorrow),
            TaskEntity(id = 4, goalId = 1, title = "future", dueDate = 5_000L),
        )

        val actual = todayCandidateTasks(tasks, tomorrow)

        assertEquals(listOf(1L, 2L), actual.map { it.id })
    }

    @Test
    fun `default goal id for milestone returns null on missing milestone or unavailable goal`() {
        val milestone = MonthlyMilestoneEntity(
            id = 1,
            monthlyPlanId = 1,
            goalId = 10,
            roleId = null,
            startDate = null,
            title = "A",
            dueDate = null,
        )

        assertEquals(10L, defaultGoalIdForMilestone(milestone, setOf(10L, 20L)))
        assertNull(defaultGoalIdForMilestone(milestone, setOf(20L)))
        assertNull(defaultGoalIdForMilestone(null, setOf(10L)))
    }
}
