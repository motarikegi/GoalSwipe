package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "event_logs")
data class EventLogEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "event")
    val event: String,
    @ColumnInfo(name = "payload")
    val payload: String? = null,
    @ColumnInfo(name = "at")
    val at: Long = System.currentTimeMillis(),
)

