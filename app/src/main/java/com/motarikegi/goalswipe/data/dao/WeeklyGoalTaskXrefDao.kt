package com.motarikegi.goalswipe.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.motarikegi.goalswipe.data.entity.WeeklyGoalTaskXrefEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeeklyGoalTaskXrefDao {
    @Query("SELECT * FROM weekly_goal_task_xref")
    fun observeAll(): Flow<List<WeeklyGoalTaskXrefEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: WeeklyGoalTaskXrefEntity)

    @Query("DELETE FROM weekly_goal_task_xref WHERE weekly_goal_id = :weeklyGoalId")
    suspend fun deleteByWeeklyGoal(weeklyGoalId: Long)

    @Query(
        "DELETE FROM weekly_goal_task_xref " +
            "WHERE weekly_goal_id != :weeklyGoalId AND task_id IN (:taskIds) " +
            "AND weekly_goal_id IN (SELECT id FROM weekly_goals WHERE week_start = " +
            "(SELECT week_start FROM weekly_goals WHERE id = :weeklyGoalId))"
    )
    suspend fun deleteByTaskIdsExceptWeeklyGoal(weeklyGoalId: Long, taskIds: List<Long>)
}
