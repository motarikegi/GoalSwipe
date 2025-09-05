package com.motarikegi.goalswipe.data

import androidx.room.withTransaction
import com.motarikegi.goalswipe.data.dao.DailySummaryDao
import com.motarikegi.goalswipe.data.dao.EventLogDao
import com.motarikegi.goalswipe.data.dao.GoalDao
import com.motarikegi.goalswipe.data.dao.JournalDao
import com.motarikegi.goalswipe.data.dao.RoleDao
import com.motarikegi.goalswipe.data.dao.TaskDao
import com.motarikegi.goalswipe.data.dao.WeeklyCompassDao
import com.motarikegi.goalswipe.data.dao.ValueDao
import com.motarikegi.goalswipe.data.dao.WeeklyGoalDao
import com.motarikegi.goalswipe.data.dao.TaskValueXrefDao
import com.motarikegi.goalswipe.data.dao.ReviewSummaryDao
import com.motarikegi.goalswipe.data.dao.WeeklyGuidelineDao
import com.motarikegi.goalswipe.data.dao.CompassDao
import com.motarikegi.goalswipe.data.entity.DailySummaryEntity
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.data.entity.JournalEntryEntity
import com.motarikegi.goalswipe.data.entity.RoleEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.data.entity.WeeklyCompassItemEntity
import com.motarikegi.goalswipe.data.entity.ValueEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGoalEntity
import com.motarikegi.goalswipe.data.entity.ReviewSummaryEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGuidelineEntity
import com.motarikegi.goalswipe.data.entity.WeeklyThemeEntity
import com.motarikegi.goalswipe.data.entity.CompassItemEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

class TaskRepository(private val db: AppDatabase) {
    private val goalDao: GoalDao = db.goalDao()
    private val taskDao: TaskDao = db.taskDao()
    private val dailyDao: DailySummaryDao = db.dailySummaryDao()
    private val roleDao: RoleDao = db.roleDao()
    private val weeklyDao: WeeklyCompassDao = db.weeklyCompassDao()
    private val journalDao: JournalDao = db.journalDao()
    private val eventDao: EventLogDao = db.eventLogDao()
    private val valueDao: ValueDao = db.valueDao()
    private val weeklyGoalDao: WeeklyGoalDao = db.weeklyGoalDao()
    private val xrefDao: TaskValueXrefDao = db.taskValueXrefDao()
    private val reviewDao: ReviewSummaryDao = db.reviewSummaryDao()
    private val guidelineDao: WeeklyGuidelineDao = db.weeklyGuidelineDao()
    private val compassDao: CompassDao = db.compassDao()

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

    // Roles
    fun observeRoles(): Flow<List<RoleEntity>> = roleDao.observeActive()
    suspend fun upsertRole(role: RoleEntity): Long = roleDao.upsert(role)
    suspend fun archiveRole(id: Long, archived: Boolean) {
        roleDao.setArchived(id, archived, System.currentTimeMillis())
    }
    suspend fun reorderRole(id: Long, newOrder: Int) {
        roleDao.updateOrder(id, newOrder, System.currentTimeMillis())
    }
    suspend fun isRoleNameDuplicate(name: String): Boolean = roleDao.findByName(name) != null

    // Weekly compass
    fun observeWeeklyCompass(weekStart: Long): Flow<List<WeeklyCompassItemEntity>> = weeklyDao.observeByWeek(weekStart)
    suspend fun upsertWeeklyCompassItem(item: WeeklyCompassItemEntity): Long = weeklyDao.upsert(item)

    // Journal
    suspend fun upsertJournal(dateStart: Long, body: String): Long = journalDao.upsert(
        JournalEntryEntity(date = dateStart, body = body)
    )

    // Task field updates
    suspend fun setTaskAbc(taskId: Long, abc: String) {
        taskDao.updateAbc(taskId, abc, System.currentTimeMillis())
    }

    suspend fun bumpTaskOrder(taskId: Long, delta: Int) {
        val t = taskDao.getById(taskId) ?: return
        val next = (t.order + delta).coerceAtLeast(0)
        taskDao.updateOrder(taskId, next, System.currentTimeMillis())
    }

    suspend fun setTaskStatus(taskId: Long, status: String) {
        taskDao.updateStatus(taskId, status, System.currentTimeMillis())
    }

    suspend fun forwardTask(taskId: Long, days: Int = 1) {
        val t = taskDao.getById(taskId) ?: return
        val base = (t.dueDate ?: System.currentTimeMillis())
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = base; add(java.util.Calendar.DAY_OF_MONTH, days) }
        taskDao.updateDueDate(taskId, cal.timeInMillis, System.currentTimeMillis())
    }

    suspend fun blockTask(taskId: Long, startAt: Long, endAt: Long) {
        taskDao.setTimeBlock(taskId, startAt, endAt, System.currentTimeMillis())
    }

    suspend fun delegateTask(taskId: Long, to: String) {
        taskDao.delegateTo(taskId, to, System.currentTimeMillis())
    }

    // Values
    fun observeValues(): Flow<List<ValueEntity>> = valueDao.observeAll()
    suspend fun upsertValue(name: String, color: Int? = null, order: Int = 0): Long =
        valueDao.upsert(ValueEntity(name = name, color = color, order = order))

    // Weekly goals
    fun observeWeeklyGoals(weekStart: Long): Flow<List<WeeklyGoalEntity>> = weeklyGoalDao.observeByWeek(weekStart)
    suspend fun upsertWeeklyGoal(
        weekStart: Long,
        roleId: Long,
        valueId: Long?,
        title: String,
        notes: String?,
        priority: Int = 1,
        status: String = "open",
    ) = weeklyGoalDao.upsert(
        WeeklyGoalEntity(
            weekStart = weekStart,
            roleId = roleId,
            valueId = valueId,
            title = title,
            notes = notes,
            priority = priority,
            status = status
        )
    )

    // Task-value tags
    suspend fun setTaskValues(taskId: Long, valueIds: List<Long>) {
        db.withTransaction {
            xrefDao.deleteByTask(taskId)
            valueIds.forEach { vid -> xrefDao.insert(com.motarikegi.goalswipe.data.entity.TaskValueXrefEntity(taskId, vid)) }
        }
    }

    // Review summary
    fun observeReviewSummary(weekStart: Long): Flow<ReviewSummaryEntity?> = reviewDao.observeByWeek(weekStart)
    suspend fun upsertReviewSummary(entity: ReviewSummaryEntity): Long = reviewDao.upsert(entity)

    // Weekly Guideline & Themes
    fun observeWeeklyGuideline(weekStart: Long): Flow<WeeklyGuidelineEntity?> = guidelineDao.observeGuideline(weekStart)
    fun observeWeeklyThemes(guidelineId: Long): Flow<List<WeeklyThemeEntity>> = guidelineDao.observeThemes(guidelineId)
    suspend fun ensureWeeklyGuideline(weekStart: Long): Long {
        val existing = guidelineDao.getGuideline(weekStart)
        return existing?.id ?: guidelineDao.upsertGuideline(WeeklyGuidelineEntity(weekStart = weekStart))
    }
    suspend fun upsertWeeklyTheme(guidelineId: Long, title: String, priority: Int = 1, tagsCsv: String? = null, notes: String? = null) =
        guidelineDao.upsertTheme(WeeklyThemeEntity(guidelineId = guidelineId, title = title, priority = priority, tagsCsv = tagsCsv, notes = notes))

    // Compass
    fun observeCompass(weekStart: Long): Flow<List<CompassItemEntity>> = compassDao.observeByWeek(weekStart)
    suspend fun upsertCompassItem(weekStart: Long, roleId: Long, goal: String, themeTag: String?, priority: Int) =
        compassDao.upsert(CompassItemEntity(weekStart = weekStart, roleId = roleId, goal = goal, themeTag = themeTag, priority = priority))

    // Allocation: Guideline -> Compass (simple heuristic MVP)
    suspend fun allocateFromGuideline(weekStart: Long) {
        ensureWeeklyGuideline(weekStart)
        val active = roleDao.getActiveOnce()
        var index = 0
        active.forEach { role ->
            val title = "今週の重点: ${role.name}"
            upsertCompassItem(weekStart, role.id, title, themeTag = null, priority = 1 + (index % 3))
            index++
        }
    }

    // Summarize: Compass -> Guideline (simple clustering MVP)
    suspend fun summarizeFromCompass(weekStart: Long) {
        val guidelineId = ensureWeeklyGuideline(weekStart)
        // create a simple summary theme
        upsertWeeklyTheme(guidelineId, title = "今週のテーマ候補", priority = 1)
    }

    private fun todayInt(): Int {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return y * 10000 + m * 100 + d
    }
}
