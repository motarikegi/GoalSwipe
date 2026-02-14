package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.WeeklyGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeeklyGoalDao {
    @Query("SELECT * FROM weekly_goals WHERE week_start = :weekStart ORDER BY id ASC")
    fun observeByWeek(weekStart: Long): Flow<List<WeeklyGoalEntity>>

    @Query("SELECT * FROM weekly_goals WHERE week_start = :weekStart ORDER BY role_id ASC, priority ASC, id ASC")
    suspend fun listByWeek(weekStart: Long): List<WeeklyGoalEntity>

    @Query("DELETE FROM weekly_goals WHERE week_start = :weekStart")
    suspend fun deleteByWeek(weekStart: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WeeklyGoalEntity): Long

    @Delete
    suspend fun delete(entity: WeeklyGoalEntity)
}
