package com.motarikegi.goalswipe.mvp.room.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "weekly_guidelines_mvp", indices = [Index(value=["week_start"], unique = true)])
data class WeeklyGuideline(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "week_start") val weekStart: Long,
)

@Entity(
    tableName = "weekly_themes_mvp",
    foreignKeys = [
        ForeignKey(
            entity = WeeklyGuideline::class,
            parentColumns = ["id"],
            childColumns = ["guideline_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("guideline_id"), Index("priority")]
)
data class WeeklyTheme(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "guideline_id") val guidelineId: Long,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "tags_csv") val tagsCsv: String? = null,
    @ColumnInfo(name = "priority") val priority: Int = 1,
    @ColumnInfo(name = "notes") val notes: String? = null,
)

