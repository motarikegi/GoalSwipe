package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.CompassItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CompassDao {
    @Query("SELECT * FROM compass_items WHERE week_start = :weekStart ORDER BY role_id ASC, priority ASC")
    fun observeByWeek(weekStart: Long): Flow<List<CompassItemEntity>>

    @Query("DELETE FROM compass_items WHERE week_start = :weekStart")
    suspend fun deleteByWeek(weekStart: Long): Int

    @Query("DELETE FROM compass_items WHERE week_start = :weekStart AND role_id = :roleId")
    suspend fun deleteByWeekAndRole(weekStart: Long, roleId: Long): Int

    @Query("SELECT * FROM compass_items WHERE week_start = :weekStart ORDER BY priority ASC, id ASC")
    suspend fun listByWeek(weekStart: Long): List<CompassItemEntity>

    @Query(
        "UPDATE compass_items " +
            "SET goal = :goal, updated_at = :updatedAt " +
            "WHERE week_start = :weekStart AND source_weekly_goal_id = :weeklyGoalId"
    )
    suspend fun syncGoalBySourceWeeklyGoal(weekStart: Long, weeklyGoalId: Long, goal: String, updatedAt: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CompassItemEntity): Long

    @Delete
    suspend fun delete(item: CompassItemEntity)
}
