package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "missions",
    foreignKeys = [
        ForeignKey(
            entity = ValueEntity::class,
            parentColumns = ["id"],
            childColumns = ["value_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("value_id")]
)
data class MissionEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "value_id") val valueId: Long,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "statement") val statement: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

