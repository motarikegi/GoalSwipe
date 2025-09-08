package com.motarikegi.goalswipe.mvp.room.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "goals_mvp",
    foreignKeys = [
        ForeignKey(
            entity = Mission::class,
            parentColumns = ["id"],
            childColumns = ["mission_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("mission_id"), Index("target_date")]
)
data class Goal(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "mission_id") val missionId: Long?,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "description") val description: String? = null,
    @ColumnInfo(name = "target_date") val targetDate: Long? = null,
    @ColumnInfo(name = "smart_specific") val smartSpecific: String? = null,
    @ColumnInfo(name = "smart_measurable") val smartMeasurable: String? = null,
    @ColumnInfo(name = "smart_achievable") val smartAchievable: String? = null,
    @ColumnInfo(name = "smart_relevant") val smartRelevant: String? = null,
    @ColumnInfo(name = "smart_timebound") val smartTimebound: String? = null,
)

