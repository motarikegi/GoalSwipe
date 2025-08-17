package com.motarikegi.goalswipe.data

import androidx.room.withTransaction
import com.motarikegi.goalswipe.data.dao.DailySummaryDao
import com.motarikegi.goalswipe.data.dao.GoalDao
import com.motarikegi.goalswipe.data.dao.TaskDao
import com.motarikegi.goalswipe.data.entity.DailySummaryEntity
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

class TaskRepository(private val db: AppDatabase) {
    private val goalDao: GoalDao = db.goalDao()
    private val taskDao: TaskDao = db.taskDao()
    private val dailyDao: DailySummaryDao = db.dailySummaryDao()

    // Goals
    fun observeGoals(): Flow<List<GoalEntity>> = goalDao.observeAll()
    suspend fun upsertGoal(goal: GoalEntity): Long = goalDao.upsert(goal)
    suspend fun deleteGoal(goal: GoalEntity) = goalDao.delete(goal)

    // Tasks
    fun observePendingTasks(): Flow<List<TaskEntity>> = taskDao.observePending()
    fun observeTasksForGoal(goalId: Long): Flow<List<TaskEntity>> = taskDao.observeForGoal(goalId)
    fun observeCompletedTasks(): Flow<List<TaskEntity>> = taskDao.observeCompleted()
    suspend fun upsertTask(task: TaskEntity): Long = taskDao.upsert(task)
    suspend fun deleteTask(task: TaskEntity) = taskDao.delete(task)

    fun observeTotalXp(): Flow<Int> = taskDao.observeTotalXp().map { it ?: 0 }

    fun observeTodaySummary(): Flow<DailySummaryEntity?> = dailyDao.observeByDate(todayInt())

    suspend fun completeTask(taskId: Long) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val updated = taskDao.markCompleted(taskId, now)
            if (updated > 0) {
                // reflect in today's summary
                val date = todayInt()
                val task = taskDao.getById(taskId)
                val xp = task?.xp ?: 0
                val affected = dailyDao.accumulate(date, 1, xp)
                if (affected == 0) {
                    dailyDao.upsert(
                        DailySummaryEntity(
                            date = date,
                            completedTasks = 1,
                            xpEarned = xp
                        )
                    )
                }
            }
        }
    }

    suspend fun markIncomplete(taskId: Long) {
        db.withTransaction {
            val task = taskDao.getById(taskId)
            val updated = taskDao.markIncomplete(taskId)
            if (updated > 0 && task != null && task.completedAt != null) {
                // roll back from the day it was completed; for simplicity, adjust today
                val date = todayInt()
                val xp = task.xp
                val affected = dailyDao.accumulate(date, -1, -xp)
                if (affected == 0) {
                    dailyDao.upsert(
                        DailySummaryEntity(
                            date = date,
                            completedTasks = 0,
                            xpEarned = 0
                        )
                    )
                }
            }
        }
    }

    private fun todayInt(): Int {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return y * 10000 + m * 100 + d
    }
}

