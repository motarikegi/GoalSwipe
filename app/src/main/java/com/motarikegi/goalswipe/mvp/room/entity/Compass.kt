package com.motarikegi.goalswipe.mvp.room.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "compass_items_mvp", indices = [Index("week_start"), Index("role_id"), Index("priority")])
data class CompassItem(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "week_start") val weekStart: Long,
    @ColumnInfo(name = "role_id") val roleId: Long,
    @ColumnInfo(name = "goal") val goal: String,
    @ColumnInfo(name = "theme_tag") val themeTag: String? = null,
    @ColumnInfo(name = "priority") val priority: Int = 1,
    @ColumnInfo(name = "status") val status: String = "open",
)

