package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.WeeklyCompassItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeeklyCompassDao {
    @Query("SELECT * FROM weekly_compass_items WHERE week_start = :weekStart ORDER BY id ASC")
    fun observeByWeek(weekStart: Long): Flow<List<WeeklyCompassItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WeeklyCompassItemEntity): Long

    @Delete
    suspend fun delete(item: WeeklyCompassItemEntity)
}

