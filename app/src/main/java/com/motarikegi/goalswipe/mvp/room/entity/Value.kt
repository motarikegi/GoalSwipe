package com.motarikegi.goalswipe.mvp.room.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "core_values_mvp", indices = [Index("order_index"), Index(value=["name"], unique = true)])
data class Value(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "color") val color: Int? = null,
    @ColumnInfo(name = "order_index") val order: Int = 0,
)
