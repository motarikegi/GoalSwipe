package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "monthly_milestones",
    foreignKeys = [
        ForeignKey(
            entity = MonthlyPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["monthly_plan_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = RoleEntity::class,
            parentColumns = ["id"],
            childColumns = ["role_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("monthly_plan_id"), Index("goal_id"), Index("role_id"), Index("start_date"), Index("due_date")]
)
data class MonthlyMilestoneEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "monthly_plan_id") val monthlyPlanId: Long,
    @ColumnInfo(name = "goal_id") val goalId: Long?,
    @ColumnInfo(name = "role_id") val roleId: Long?,
    @ColumnInfo(name = "start_date") val startDate: Long?,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "due_date") val dueDate: Long?,
)
