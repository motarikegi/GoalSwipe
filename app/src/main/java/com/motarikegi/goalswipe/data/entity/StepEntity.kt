package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "steps",
    foreignKeys = [
        ForeignKey(entity = GoalEntity::class, parentColumns = ["id"], childColumns = ["goal_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("goal_id"), Index("deadline"), Index("priority")]
)
data class StepEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "goal_id") val goalId: Long,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "deadline") val deadline: Long? = null,
    @ColumnInfo(name = "priority") val priority: Int = 1,
    @ColumnInfo(name = "status") val status: String = "open",
    @ColumnInfo(name = "order_index") val order: Int = 0,
)

