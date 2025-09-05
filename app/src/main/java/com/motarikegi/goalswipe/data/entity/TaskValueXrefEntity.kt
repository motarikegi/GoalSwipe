package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "task_value_xref",
    primaryKeys = ["task_id", "value_id"],
    foreignKeys = [
        ForeignKey(entity = TaskEntity::class, parentColumns = ["id"], childColumns = ["task_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ValueEntity::class, parentColumns = ["id"], childColumns = ["value_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("value_id")]
)
data class TaskValueXrefEntity(
    @ColumnInfo(name = "task_id") val taskId: Long,
    @ColumnInfo(name = "value_id") val valueId: Long,
)

