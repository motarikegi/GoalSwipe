package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "weekly_compass_items",
    foreignKeys = [
        ForeignKey(
            entity = RoleEntity::class,
            parentColumns = ["id"],
            childColumns = ["role_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.NO_ACTION,
        )
    ],
    indices = [Index("week_start"), Index("role_id")]
)
data class WeeklyCompassItemEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "week_start")
    val weekStart: Long, // 週開始日の 00:00 millis (local)
    @ColumnInfo(name = "role_id")
    val roleId: Long,
    @ColumnInfo(name = "goal")
    val goal: String,
    @ColumnInfo(name = "notes")
    val notes: String? = null,
)

