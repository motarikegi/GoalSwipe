package com.motarikegi.goalswipe.ui

import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity

internal fun milestoneGoalIds(milestones: List<MonthlyMilestoneEntity>): Set<Long> =
    milestones.mapNotNull { it.goalId }.toSet()

internal fun milestoneRelatedTasks(tasks: List<TaskEntity>, milestoneGoalIds: Set<Long>): List<TaskEntity> =
    tasks.filter { it.goalId in milestoneGoalIds }

internal fun todayCandidateTasks(tasks: List<TaskEntity>, tomorrowStartMillis: Long): List<TaskEntity> =
    tasks.filter { task ->
        task.dueDate == null || task.dueDate < tomorrowStartMillis
    }

internal fun defaultGoalIdForMilestone(milestone: MonthlyMilestoneEntity?, availableGoalIds: Set<Long>): Long? {
    val milestoneGoalId = milestone?.goalId ?: return null
    return if (milestoneGoalId in availableGoalIds) milestoneGoalId else null
}
