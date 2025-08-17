package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query(
        "SELECT * FROM tasks WHERE goal_id = :goalId ORDER BY is_completed ASC, priority DESC, due_date IS NULL, due_date ASC"
    )
    fun observeForGoal(goalId: Long): Flow<List<TaskEntity>>

    @Query(
        "SELECT * FROM tasks WHERE is_completed = 0 ORDER BY priority DESC, due_date IS NULL, due_date ASC"
    )
    fun observePending(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE is_completed = 1")
    fun observeCompleted(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("UPDATE tasks SET is_completed = 1, completed_at = :completedAt WHERE id = :taskId AND is_completed = 0")
    suspend fun markCompleted(taskId: Long, completedAt: Long): Int

    @Query("UPDATE tasks SET is_completed = 0, completed_at = NULL WHERE id = :taskId AND is_completed = 1")
    suspend fun markIncomplete(taskId: Long): Int

    @Query("SELECT SUM(xp) FROM tasks WHERE is_completed = 1")
    fun observeTotalXp(): Flow<Int?>
}

