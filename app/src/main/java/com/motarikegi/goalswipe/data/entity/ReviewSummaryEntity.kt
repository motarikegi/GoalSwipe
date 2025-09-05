package com.motarikegi.goalswipe.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "review_summaries", indices = [Index("week_start")])
data class ReviewSummaryEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "week_start") val weekStart: Long,
    @ColumnInfo(name = "summary_text") val summaryText: String,
    @ColumnInfo(name = "value_alignment_score") val valueAlignmentScore: Int = 0,
    @ColumnInfo(name = "role_balance_score") val roleBalanceScore: Int = 0,
    @ColumnInfo(name = "forwarded_rate") val forwardedRate: Int = 0,
    @ColumnInfo(name = "done_rate") val doneRate: Int = 0,
)

