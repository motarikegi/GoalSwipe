package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "core_values", indices = [Index("order_index"), Index(value = ["name"], unique = true)])
data class ValueEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "principle")
    val principle: String? = null,
    @ColumnInfo(name = "color")
    val color: Int? = null,
    @ColumnInfo(name = "order_index")
    val order: Int = 0,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
)
