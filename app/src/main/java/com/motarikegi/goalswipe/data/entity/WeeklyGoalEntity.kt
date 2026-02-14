package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "weekly_goals",
    foreignKeys = [
        ForeignKey(entity = RoleEntity::class, parentColumns = ["id"], childColumns = ["role_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ValueEntity::class, parentColumns = ["id"], childColumns = ["value_id"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("week_start"), Index("role_id"), Index("value_id"), Index("goal_id")]
)
data class WeeklyGoalEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "week_start") val weekStart: Long,
    @ColumnInfo(name = "role_id") val roleId: Long,
    @ColumnInfo(name = "value_id") val valueId: Long? = null,
    @ColumnInfo(name = "goal_id") val goalId: Long? = null,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "priority") val priority: Int = 1, // 1..3
    @ColumnInfo(name = "status") val status: String = "open", // open/done
    @ColumnInfo(name = "notes") val notes: String? = null,
)
