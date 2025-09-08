package com.motarikegi.goalswipe.mvp.room.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "logs_mvp")
data class Log(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "event") val event: String,
    @ColumnInfo(name = "payload") val payload: String? = null,
    @ColumnInfo(name = "at") val at: Long = System.currentTimeMillis(),
)

