package com.motarikegi.goalswipe.mvp.room.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks_mvp",
    foreignKeys = [
        ForeignKey(
            entity = Goal::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = Role::class,
            parentColumns = ["id"],
            childColumns = ["role_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("status"), Index("due_date"), Index("role_id"), Index("goal_id"), Index("urgency","importance")]
)
data class Task(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "goal_id") val goalId: Long?,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "note") val note: String? = null,
    @ColumnInfo(name = "role_id") val roleId: Long?,
    @ColumnInfo(name = "urgency") val urgency: Int = 1,
    @ColumnInfo(name = "importance") val importance: Int = 1,
    @ColumnInfo(name = "abc") val abc: String = "B",
    @ColumnInfo(name = "estimate_min") val estimateMin: Int? = null,
    @ColumnInfo(name = "due_date") val dueDate: Long? = null,
    @ColumnInfo(name = "status") val status: String = "open",
)

