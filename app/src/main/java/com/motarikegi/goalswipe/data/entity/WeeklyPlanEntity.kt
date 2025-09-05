package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index

@Entity(tableName = "weekly_plans", indices = [Index("week_start")])
data class WeeklyPlanEntity(
    @androidx.room.PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "week_start") val weekStart: Long,
    @ColumnInfo(name = "notes") val notes: String? = null,
)

@Entity(tableName = "weekly_plan_task_xref", primaryKeys = ["weekly_plan_id", "task_id"])
data class WeeklyPlanTaskXref(
    @ColumnInfo(name = "weekly_plan_id") val weeklyPlanId: Long,
    @ColumnInfo(name = "task_id") val taskId: Long,
    @ColumnInfo(name = "ord") val order: Int = 0,
)

