package com.motarikegi.goalswipe.mvp.room.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "monthly_plans_mvp", indices = [Index("month_start")])
data class MonthlyPlan(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "month_start") val monthStart: Long,
    @ColumnInfo(name = "focus_text") val focusText: String? = null,
    @ColumnInfo(name = "notes") val notes: String? = null,
)

