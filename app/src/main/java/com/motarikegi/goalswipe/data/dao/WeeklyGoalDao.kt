package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.WeeklyGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeeklyGoalDao {
    @Query("SELECT * FROM weekly_goals WHERE week_start = :weekStart ORDER BY id ASC")
    fun observeByWeek(weekStart: Long): Flow<List<WeeklyGoalEntity>>

    @Query("DELETE FROM weekly_goals WHERE week_start = :weekStart")
    suspend fun deleteByWeek(weekStart: Long): Int

    @Query("DELETE FROM weekly_goals WHERE goal_id = :goalId")
    suspend fun deleteByGoalId(goalId: Long): Int

    // Preserve foreign-key children when editing an existing row.
    @Upsert
    suspend fun upsertRow(entity: WeeklyGoalEntity): Long

    suspend fun upsert(entity: WeeklyGoalEntity): Long {
        val insertedId = upsertRow(entity)
        return if (insertedId == -1L) entity.id else insertedId
    }

    @Delete
    suspend fun delete(entity: WeeklyGoalEntity)
}
