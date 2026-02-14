package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "weekly_guidelines",
    indices = [Index("week_start", unique = true)]
)
data class WeeklyGuidelineEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "week_start") val weekStart: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "weekly_themes",
    foreignKeys = [
        ForeignKey(
            entity = WeeklyGuidelineEntity::class,
            parentColumns = ["id"],
            childColumns = ["guideline_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("guideline_id"), Index("priority")]
)
data class WeeklyThemeEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "guideline_id") val guidelineId: Long,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "tags_csv") val tagsCsv: String? = null,
    @ColumnInfo(name = "priority") val priority: Int = 1,
    @ColumnInfo(name = "notes") val notes: String? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "compass_items",
    indices = [Index("week_start"), Index("role_id"), Index("priority"), Index("source_weekly_goal_id")]
)
data class CompassItemEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "week_start") val weekStart: Long,
    @ColumnInfo(name = "role_id") val roleId: Long,
    @ColumnInfo(name = "goal") val goal: String,
    @ColumnInfo(name = "theme_tag") val themeTag: String? = null,
    @ColumnInfo(name = "priority") val priority: Int = 1,
    @ColumnInfo(name = "status") val status: String = "open",
    @ColumnInfo(name = "value_id") val valueId: Long? = null,
    @ColumnInfo(name = "source_weekly_goal_id") val sourceWeeklyGoalId: Long? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
)
