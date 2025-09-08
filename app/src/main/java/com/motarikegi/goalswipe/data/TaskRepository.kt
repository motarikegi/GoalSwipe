package com.motarikegi.goalswipe.data

import androidx.room.withTransaction
import com.motarikegi.goalswipe.data.dao.DailySummaryDao
import com.motarikegi.goalswipe.data.dao.EventLogDao
import com.motarikegi.goalswipe.data.dao.GoalDao
import com.motarikegi.goalswipe.data.dao.JournalDao
import com.motarikegi.goalswipe.data.dao.RoleDao
import com.motarikegi.goalswipe.data.dao.TaskDao
import com.motarikegi.goalswipe.data.dao.ValueDao
import com.motarikegi.goalswipe.data.dao.WeeklyGoalDao
import com.motarikegi.goalswipe.data.dao.TaskValueXrefDao
import com.motarikegi.goalswipe.data.dao.ReviewSummaryDao
import com.motarikegi.goalswipe.data.dao.WeeklyGuidelineDao
import com.motarikegi.goalswipe.data.dao.CompassDao
import com.motarikegi.goalswipe.data.dao.MissionDao
import com.motarikegi.goalswipe.data.dao.MonthlyMilestoneDao
import com.motarikegi.goalswipe.data.dao.MonthlyPlanDao
import com.motarikegi.goalswipe.data.entity.DailySummaryEntity
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.data.entity.JournalEntryEntity
import com.motarikegi.goalswipe.data.entity.RoleEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.data.entity.ValueEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGoalEntity
import com.motarikegi.goalswipe.data.entity.ReviewSummaryEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGuidelineEntity
import com.motarikegi.goalswipe.data.entity.WeeklyThemeEntity
import com.motarikegi.goalswipe.data.entity.CompassItemEntity
import com.motarikegi.goalswipe.data.entity.MissionEntity
import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.MonthlyPlanEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.time.Instant
import com.motarikegi.goalswipe.domain.PriorityClassifier

class TaskRepository(private val db: AppDatabase) {
    private val goalDao: GoalDao = db.goalDao()
    private val taskDao: TaskDao = db.taskDao()
    private val dailyDao: DailySummaryDao = db.dailySummaryDao()
    private val roleDao: RoleDao = db.roleDao()
    private val journalDao: JournalDao = db.journalDao()
    private val eventDao: EventLogDao = db.eventLogDao()
    private val valueDao: ValueDao = db.valueDao()
    private val weeklyGoalDao: WeeklyGoalDao = db.weeklyGoalDao()
    private val xrefDao: TaskValueXrefDao = db.taskValueXrefDao()
    private val reviewDao: ReviewSummaryDao = db.reviewSummaryDao()
    private val guidelineDao: WeeklyGuidelineDao = db.weeklyGuidelineDao()
    private val compassDao: CompassDao = db.compassDao()
    private val missionDao: MissionDao = db.missionDao()
    private val milestoneDao: MonthlyMilestoneDao = db.monthlyMilestoneDao()
    private val monthlyPlanDao: MonthlyPlanDao = db.monthlyPlanDao()

    // Goals
    fun observeGoals(): Flow<List<GoalEntity>> = goalDao.observeAll()
    suspend fun upsertGoal(goal: GoalEntity): Long = goalDao.upsert(goal)
    suspend fun deleteGoal(goal: GoalEntity) = goalDao.delete(goal)

    // Tasks
    fun observePendingTasks(): Flow<List<TaskEntity>> = taskDao.observePending()
    fun observeTasksForGoal(goalId: Long): Flow<List<TaskEntity>> = taskDao.observeForGoal(goalId)
    fun observeCompletedTasks(): Flow<List<TaskEntity>> = taskDao.observeCompleted()
    suspend fun upsertTask(task: TaskEntity): Long = taskDao.upsert(task)
    suspend fun upsertTaskClassified(task: TaskEntity): Long {
        val dueAt = task.dueDate?.let { Instant.ofEpochMilli(it) }
        val res = PriorityClassifier.classify(
            urgency = task.urgency,
            importance = task.importance,
            dueAt = dueAt,
            estimateMin = task.estimateMin,
            roleWeight = 1.0,
        )
        val save = task.copy(abc = res.abc.toString(), order = res.rank)
        return taskDao.upsert(save)
    }
    suspend fun deleteTask(task: TaskEntity) = taskDao.delete(task)

    fun observeTotalXp(): Flow<Int> = taskDao.observeTotalXp().map { it ?: 0 }

    fun observeWeeklyQ2Ratio(weekStart: Long): Flow<Float> {
        val start = weekStart
        val end = Calendar.getInstance().apply { timeInMillis = weekStart; add(Calendar.DAY_OF_MONTH, 7) }.timeInMillis
        val total = taskDao.observeCompletedCountBetween(start, end)
        val q2 = taskDao.observeCompletedQ2CountBetween(start, end)
        return kotlinx.coroutines.flow.combine(total, q2) { t, q ->
            if (t <= 0) 0f else (q.toFloat() / t.toFloat())
        }
    }

    // Quadrant stats and lists
    data class QuadrantCardData(
        val count: Int,
        val totalEstimate: Int,
        val top: TaskEntity?,
    )

    fun observeQ1Card(): Flow<QuadrantCardData> =
        kotlinx.coroutines.flow.combine(
            taskDao.observeQ1Count(),
            taskDao.observeQ1EstimateSum().map { it ?: 0 },
            taskDao.observeQ1Top()
        ) { c, s, t -> QuadrantCardData(c, s, t) }

    fun observeQ2Card(): Flow<QuadrantCardData> =
        kotlinx.coroutines.flow.combine(
            taskDao.observeQ2Count(),
            taskDao.observeQ2EstimateSum().map { it ?: 0 },
            taskDao.observeQ2Top()
        ) { c, s, t -> QuadrantCardData(c, s, t) }

    fun observeQ3Card(): Flow<QuadrantCardData> =
        kotlinx.coroutines.flow.combine(
            taskDao.observeQ3Count(),
            taskDao.observeQ3EstimateSum().map { it ?: 0 },
            taskDao.observeQ3Top()
        ) { c, s, t -> QuadrantCardData(c, s, t) }

    fun observeQ4Card(): Flow<QuadrantCardData> =
        kotlinx.coroutines.flow.combine(
            taskDao.observeQ4Count(),
            taskDao.observeQ4EstimateSum().map { it ?: 0 },
            taskDao.observeQ4Top()
        ) { c, s, t -> QuadrantCardData(c, s, t) }

    fun observeQuadrantList(quadrant: Int): Flow<List<TaskEntity>> = when (quadrant) {
        1 -> taskDao.observeQ1List()
        2 -> taskDao.observeQ2List()
        3 -> taskDao.observeQ3List()
        else -> taskDao.observeQ4List()
    }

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

    // Weekly compass (legacy removed): use Compass API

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

    // Missions
    fun observeMissions(): Flow<List<MissionEntity>> = missionDao.observeAll()
    fun observeMissionsForValue(valueId: Long): Flow<List<MissionEntity>> = missionDao.observeForValue(valueId)
    suspend fun upsertMission(valueId: Long, title: String, statement: String?): Long =
        missionDao.upsert(MissionEntity(valueId = valueId, title = title, statement = statement))
    suspend fun deleteMission(entity: MissionEntity) = missionDao.delete(entity)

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

    suspend fun updateWeeklyTheme(theme: WeeklyThemeEntity) = guidelineDao.upsertTheme(theme)
    suspend fun deleteWeeklyTheme(theme: WeeklyThemeEntity) = guidelineDao.deleteTheme(theme)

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

    // Monthly master list (MVP): 当月に期日のあるタスク、または未期限かつ重要(importance>=2)
    fun observeMonthlyMaster(monthStart: Long): Flow<List<TaskEntity>> {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = monthStart; add(java.util.Calendar.MONTH, 1) }
        val monthEnd = cal.timeInMillis
        return taskDao.observePending().map { list ->
            list.filter { t ->
                val due = t.dueDate
                (due != null && due >= monthStart && due < monthEnd) || (due == null && t.importance >= 2)
            }.sortedWith(compareBy<TaskEntity> { it.dueDate == null }.thenBy { it.dueDate ?: Long.MAX_VALUE })
        }
    }

    // Monthly milestones
    fun observeMilestones(planId: Long): Flow<List<MonthlyMilestoneEntity>> = milestoneDao.observeForPlan(planId)
    suspend fun upsertMilestone(planId: Long, title: String, dueDate: Long?, goalId: Long?): Long =
        milestoneDao.upsert(MonthlyMilestoneEntity(monthlyPlanId = planId, goalId = goalId, title = title, dueDate = dueDate))
    suspend fun deleteMilestone(entity: MonthlyMilestoneEntity) = milestoneDao.delete(entity)

    suspend fun ensureMonthlyPlan(monthStart: Long): Long {
        val existing = monthlyPlanDao.getByMonth(monthStart)
        return existing?.id ?: monthlyPlanDao.upsert(MonthlyPlanEntity(monthStart = monthStart, focusText = null, notes = null))
    }

    // Breadcrumb helper (Task -> Goal -> Mission -> Value)
    data class Breadcrumb(val goalTitle: String?, val missionTitle: String?, val valueName: String?)
    suspend fun breadcrumbForTask(task: TaskEntity): Breadcrumb {
        val goal = task.goalId?.let { goalDao.getById(it) }
        val mission = goal?.missionId?.let { missionDao.getById(it) }
        val value = mission?.valueId?.let { valueDao.observeAll() } // not available sync
        // Best-effort: value name omitted in this sync path; UI can join via cached lists
        return Breadcrumb(goal?.title, mission?.title, null)
    }
}
