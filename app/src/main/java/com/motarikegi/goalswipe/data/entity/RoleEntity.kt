package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "roles")
data class RoleEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "category")
    val category: String = "Self", // 仕事/家庭/地域/自分
    @ColumnInfo(name = "icon")
    val icon: String? = null, // e.g., work, home, group, person
    @ColumnInfo(name = "color")
    val color: Int? = null, // ARGB
    @ColumnInfo(name = "order_index")
    val order: Int = 0,
    @ColumnInfo(name = "archived")
    val archived: Boolean = false,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
)
