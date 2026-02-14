package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "weekly_goal_task_xref",
    primaryKeys = ["weekly_goal_id", "task_id"],
    foreignKeys = [
        ForeignKey(
            entity = WeeklyGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["weekly_goal_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["task_id"],
            onDelete = ForeignKey.CASCADE
        ),
    ],
    indices = [Index("task_id")]
)
data class WeeklyGoalTaskXrefEntity(
    @ColumnInfo(name = "weekly_goal_id") val weeklyGoalId: Long,
    @ColumnInfo(name = "task_id") val taskId: Long,
)

