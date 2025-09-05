package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.ReviewSummaryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewSummaryDao {
    @Query("SELECT * FROM review_summaries WHERE week_start = :weekStart LIMIT 1")
    fun observeByWeek(weekStart: Long): Flow<ReviewSummaryEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ReviewSummaryEntity): Long
}

