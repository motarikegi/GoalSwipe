package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MonthlyMilestoneDao {
    @Query("SELECT * FROM monthly_milestones WHERE monthly_plan_id = :planId ORDER BY COALESCE(start_date, due_date) ASC, due_date ASC, id ASC")
    fun observeForPlan(planId: Long): Flow<List<MonthlyMilestoneEntity>>

    @Query("SELECT goal_id FROM monthly_milestones WHERE id = :milestoneId LIMIT 1")
    suspend fun findGoalIdByMilestoneId(milestoneId: Long): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MonthlyMilestoneEntity): Long

    @Delete
    suspend fun delete(entity: MonthlyMilestoneEntity)
}
