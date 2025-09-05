package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "monthly_plans", indices = [Index("month_start")])
data class MonthlyPlanEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "month_start") val monthStart: Long,
    @ColumnInfo(name = "focus_text") val focusText: String? = null,
    @ColumnInfo(name = "notes") val notes: String? = null,
)

@Entity(tableName = "monthly_plan_task_xref", primaryKeys = ["monthly_plan_id", "task_id"])
data class MonthlyPlanTaskXref(
    @ColumnInfo(name = "monthly_plan_id") val monthlyPlanId: Long,
    @ColumnInfo(name = "task_id") val taskId: Long,
    @ColumnInfo(name = "ord") val order: Int = 0,
)

