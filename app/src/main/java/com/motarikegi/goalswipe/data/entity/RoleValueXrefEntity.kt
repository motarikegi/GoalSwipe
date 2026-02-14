package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "role_value_xref",
    primaryKeys = ["role_id", "value_id"],
    foreignKeys = [
        ForeignKey(
            entity = RoleEntity::class,
            parentColumns = ["id"],
            childColumns = ["role_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ValueEntity::class,
            parentColumns = ["id"],
            childColumns = ["value_id"],
            onDelete = ForeignKey.CASCADE
        ),
    ],
    indices = [Index("value_id")]
)
data class RoleValueXrefEntity(
    @ColumnInfo(name = "role_id") val roleId: Long,
    @ColumnInfo(name = "value_id") val valueId: Long,
)
