package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index as RoomIndex
import androidx.room.PrimaryKey

import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "goals",
    foreignKeys = [
        ForeignKey(
            entity = MissionEntity::class,
            parentColumns = ["id"],
            childColumns = ["mission_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [RoomIndex("mission_id"), RoomIndex("target_date")]
)
data class GoalEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "mission_id")
    val missionId: Long? = null,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "description")
    val description: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "target_date")
    val targetDate: Long? = null,
    // SMART attributes (nullable for MVP)
    @ColumnInfo(name = "smart_specific") val smartSpecific: String? = null,
    @ColumnInfo(name = "smart_measurable") val smartMeasurable: String? = null,
    @ColumnInfo(name = "smart_achievable") val smartAchievable: String? = null,
    @ColumnInfo(name = "smart_relevant") val smartRelevant: String? = null,
    @ColumnInfo(name = "smart_timebound") val smartTimebound: String? = null,
    @ColumnInfo(name = "priority")
    val priority: Int = 0,
    @ColumnInfo(name = "archived")
    val archived: Boolean = false,
)
