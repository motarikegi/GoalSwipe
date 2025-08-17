package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_summaries")
data class DailySummaryEntity(
    @PrimaryKey
    @ColumnInfo(name = "date")
    val date: Int, // yyyymmdd in local time
    @ColumnInfo(name = "completed_tasks")
    val completedTasks: Int,
    @ColumnInfo(name = "xp_earned")
    val xpEarned: Int,
)

