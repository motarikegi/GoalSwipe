package com.motarikegi.goalswipe.mvp.room.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "roles_mvp", indices = [Index("order_index")])
data class Role(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "color") val color: Int? = null,
    @ColumnInfo(name = "order_index") val order: Int = 0,
    @ColumnInfo(name = "archived") val archived: Boolean = false,
)

