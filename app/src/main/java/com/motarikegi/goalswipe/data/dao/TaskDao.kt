package com.motarikegi.goalswipe.data.dao

import androidx.room.*
import com.motarikegi.goalswipe.data.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query(
        "SELECT * FROM tasks WHERE goal_id = :goalId AND status != 'deleted' " +
            "ORDER BY is_completed ASC, " +
            "CASE abc WHEN 'A' THEN 0 WHEN 'B' THEN 1 WHEN 'C' THEN 2 ELSE 3 END, " +
            "order_index ASC, due_date IS NULL, due_date ASC"
    )
    fun observeForGoal(goalId: Long): Flow<List<TaskEntity>>

    @Query(
        "SELECT * FROM tasks WHERE is_completed = 0 AND status != 'deleted' ORDER BY " +
            "CASE abc WHEN 'A' THEN 0 WHEN 'B' THEN 1 WHEN 'C' THEN 2 ELSE 3 END, " +
            "order_index ASC, due_date IS NULL, due_date ASC"
    )
    fun observePending(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE is_completed = 1")
    fun observeCompleted(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): TaskEntity?

    // Preserve foreign-key children when editing an existing row.
    @Upsert
    suspend fun upsertRow(task: TaskEntity): Long

    suspend fun upsert(task: TaskEntity): Long {
        val insertedId = upsertRow(task)
        return if (insertedId == -1L) task.id else insertedId
    }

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

    @Query("UPDATE tasks SET abc = :abc, updated_at = :now WHERE id = :id")
    suspend fun updateAbc(id: Long, abc: String, now: Long): Int

    @Query("UPDATE tasks SET order_index = :orderIndex, updated_at = :now WHERE id = :id")
    suspend fun updateOrder(id: Long, orderIndex: Int, now: Long): Int

    @Query("UPDATE tasks SET status = :status, updated_at = :now WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, now: Long): Int

    @Query("UPDATE tasks SET due_date = :due, updated_at = :now WHERE id = :id")
    suspend fun updateDueDate(id: Long, due: Long?, now: Long): Int

    @Query("UPDATE tasks SET start_at = :startAt, end_at = :endAt, time_block = 1, updated_at = :now WHERE id = :id")
    suspend fun setTimeBlock(id: Long, startAt: Long, endAt: Long, now: Long): Int

    // Weekly Q2 ratio (completed within [start,end))
    @Query("SELECT COUNT(*) FROM tasks WHERE is_completed = 1 AND completed_at >= :start AND completed_at < :end")
    fun observeCompletedCountBetween(start: Long, end: Long): Flow<Int>

    @Query(
        "SELECT COUNT(*) FROM tasks WHERE is_completed = 1 AND completed_at >= :start AND completed_at < :end AND urgency < 1 AND importance >= 1"
    )
    fun observeCompletedQ2CountBetween(start: Long, end: Long): Flow<Int>

    // Quadrant: Q1 (urgency>=1 AND importance>=1)
    @Query(
        "SELECT COUNT(*) FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency >= 1 AND importance >= 1"
    )
    fun observeQ1Count(): Flow<Int>

    @Query(
        "SELECT SUM(estimate_min) FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency >= 1 AND importance >= 1"
    )
    fun observeQ1EstimateSum(): Flow<Int?>

    @Query(
        "SELECT * FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency >= 1 AND importance >= 1 " +
            "ORDER BY CASE abc WHEN 'A' THEN 0 WHEN 'B' THEN 1 WHEN 'C' THEN 2 ELSE 3 END, " +
            "order_index ASC, due_date IS NULL, due_date ASC LIMIT 1"
    )
    fun observeQ1Top(): Flow<TaskEntity?>

    // Quadrant: Q2 (urgency<1 AND importance>=1)
    @Query(
        "SELECT COUNT(*) FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency < 1 AND importance >= 1"
    )
    fun observeQ2Count(): Flow<Int>

    @Query(
        "SELECT SUM(estimate_min) FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency < 1 AND importance >= 1"
    )
    fun observeQ2EstimateSum(): Flow<Int?>

    @Query(
        "SELECT * FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency < 1 AND importance >= 1 " +
            "ORDER BY CASE abc WHEN 'A' THEN 0 WHEN 'B' THEN 1 WHEN 'C' THEN 2 ELSE 3 END, " +
            "order_index ASC, due_date IS NULL, due_date ASC LIMIT 1"
    )
    fun observeQ2Top(): Flow<TaskEntity?>

    // Quadrant: Q3 (urgency>=1 AND importance<1)
    @Query(
        "SELECT COUNT(*) FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency >= 1 AND importance < 1"
    )
    fun observeQ3Count(): Flow<Int>

    @Query(
        "SELECT SUM(estimate_min) FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency >= 1 AND importance < 1"
    )
    fun observeQ3EstimateSum(): Flow<Int?>

    @Query(
        "SELECT * FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency >= 1 AND importance < 1 " +
            "ORDER BY CASE abc WHEN 'A' THEN 0 WHEN 'B' THEN 1 WHEN 'C' THEN 2 ELSE 3 END, " +
            "order_index ASC, due_date IS NULL, due_date ASC LIMIT 1"
    )
    fun observeQ3Top(): Flow<TaskEntity?>

    // Quadrant: Q4 (urgency<1 AND importance<1)
    @Query(
        "SELECT COUNT(*) FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency < 1 AND importance < 1"
    )
    fun observeQ4Count(): Flow<Int>

    @Query(
        "SELECT SUM(estimate_min) FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency < 1 AND importance < 1"
    )
    fun observeQ4EstimateSum(): Flow<Int?>

    @Query(
        "SELECT * FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency < 1 AND importance < 1 " +
            "ORDER BY CASE abc WHEN 'A' THEN 0 WHEN 'B' THEN 1 WHEN 'C' THEN 2 ELSE 3 END, " +
            "order_index ASC, due_date IS NULL, due_date ASC LIMIT 1"
    )
    fun observeQ4Top(): Flow<TaskEntity?>

    // Lists for quadrant routes
    @Query(
        "SELECT * FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency >= 1 AND importance >= 1 " +
            "ORDER BY CASE abc WHEN 'A' THEN 0 WHEN 'B' THEN 1 WHEN 'C' THEN 2 ELSE 3 END, order_index ASC, due_date IS NULL, due_date ASC"
    )
    fun observeQ1List(): Flow<List<TaskEntity>>

    @Query(
        "SELECT * FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency < 1 AND importance >= 1 " +
            "ORDER BY CASE abc WHEN 'A' THEN 0 WHEN 'B' THEN 1 WHEN 'C' THEN 2 ELSE 3 END, order_index ASC, due_date IS NULL, due_date ASC"
    )
    fun observeQ2List(): Flow<List<TaskEntity>>

    @Query(
        "SELECT * FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency >= 1 AND importance < 1 " +
            "ORDER BY CASE abc WHEN 'A' THEN 0 WHEN 'B' THEN 1 WHEN 'C' THEN 2 ELSE 3 END, order_index ASC, due_date IS NULL, due_date ASC"
    )
    fun observeQ3List(): Flow<List<TaskEntity>>

    @Query(
        "SELECT * FROM tasks WHERE is_completed = 0 AND status != 'deleted' AND urgency < 1 AND importance < 1 " +
            "ORDER BY CASE abc WHEN 'A' THEN 0 WHEN 'B' THEN 1 WHEN 'C' THEN 2 ELSE 3 END, order_index ASC, due_date IS NULL, due_date ASC"
    )
    fun observeQ4List(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE is_completed = 0 AND status != 'deleted'")
    suspend fun listOpen(): List<TaskEntity>
}
