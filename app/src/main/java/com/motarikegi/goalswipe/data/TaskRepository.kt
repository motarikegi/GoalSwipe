@file:Suppress("unused", "RedundantQualifierName", "RemoveRedundantQualifierName")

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
import com.motarikegi.goalswipe.data.dao.RoleValueXrefDao
import com.motarikegi.goalswipe.data.dao.ReviewSummaryDao
import com.motarikegi.goalswipe.data.dao.WeeklyGuidelineDao
import com.motarikegi.goalswipe.data.dao.CompassDao
import com.motarikegi.goalswipe.data.dao.MissionDao
import com.motarikegi.goalswipe.data.dao.MonthlyMilestoneDao
import com.motarikegi.goalswipe.data.dao.MonthlyPlanDao
import com.motarikegi.goalswipe.data.dao.WeeklyGoalTaskXrefDao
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
import com.motarikegi.goalswipe.data.entity.RoleValueXrefEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGoalTaskXrefEntity
import com.motarikegi.goalswipe.data.model.GuidelineAllocationResult
import com.motarikegi.goalswipe.domain.CompassThemeSummarizer
import com.motarikegi.goalswipe.domain.PriorityClassifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.Calendar
import java.util.Locale

class TaskRepository(private val db: AppDatabase) {
    private val compassThemeSummarizer = CompassThemeSummarizer()
    private val goalDao: GoalDao = db.goalDao()
    private val taskDao: TaskDao = db.taskDao()
    private val dailyDao: DailySummaryDao = db.dailySummaryDao()
    private val roleDao: RoleDao = db.roleDao()
    private val journalDao: JournalDao = db.journalDao()
    private val eventDao: EventLogDao = db.eventLogDao()
    private val valueDao: ValueDao = db.valueDao()
    private val weeklyGoalDao: WeeklyGoalDao = db.weeklyGoalDao()
    private val xrefDao: TaskValueXrefDao = db.taskValueXrefDao()
    private val roleValueXrefDao: RoleValueXrefDao = db.roleValueXrefDao()
    private val reviewDao: ReviewSummaryDao = db.reviewSummaryDao()
    private val guidelineDao: WeeklyGuidelineDao = db.weeklyGuidelineDao()
    private val compassDao: CompassDao = db.compassDao()
    private val missionDao: MissionDao = db.missionDao()
    private val milestoneDao: MonthlyMilestoneDao = db.monthlyMilestoneDao()
    private val monthlyPlanDao: MonthlyPlanDao = db.monthlyPlanDao()
    private val weeklyGoalTaskXrefDao: WeeklyGoalTaskXrefDao = db.weeklyGoalTaskXrefDao()
    private fun activeGoalIdsFlow(): Flow<Set<Long>> = goalDao.observeAll().map { goals -> goals.map { it.id }.toSet() }

    // Goals
    fun observeGoals(): Flow<List<GoalEntity>> = goalDao.observeAll()
    fun observeArchivedGoals(): Flow<List<GoalEntity>> = goalDao.observeArchived()
    suspend fun upsertGoal(goal: GoalEntity): Long = goalDao.upsert(goal)
    suspend fun deleteGoal(goal: GoalEntity) = goalDao.delete(goal)
    suspend fun archiveGoal(id: Long, archived: Boolean) = goalDao.setArchived(id, archived)

    // Tasks
    fun observePendingTasks(): Flow<List<TaskEntity>> =
        kotlinx.coroutines.flow.combine(taskDao.observePending(), activeGoalIdsFlow()) { tasks, activeGoalIds ->
            tasks.filter { it.goalId in activeGoalIds }
        }
    fun observeTasksForGoal(goalId: Long): Flow<List<TaskEntity>> = taskDao.observeForGoal(goalId)
    fun observeCompletedTasks(): Flow<List<TaskEntity>> =
        kotlinx.coroutines.flow.combine(taskDao.observeCompleted(), activeGoalIdsFlow()) { tasks, activeGoalIds ->
            tasks.filter { it.goalId in activeGoalIds }
        }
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
                val date = dateInt(task.completedAt)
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

    private fun dateInt(millis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return y * 10000 + m * 100 + d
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
    fun observeRoleValueLinks(): Flow<List<RoleValueXrefEntity>> = roleValueXrefDao.observeAll()
    suspend fun setRoleValues(roleId: Long, valueIds: List<Long>) {
        db.withTransaction {
            roleValueXrefDao.deleteByRole(roleId)
            valueIds.distinct().forEach { valueId ->
                roleValueXrefDao.insert(RoleValueXrefEntity(roleId = roleId, valueId = valueId))
            }
        }
    }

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
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
            add(java.util.Calendar.DAY_OF_MONTH, days.coerceAtLeast(1))
        }
        taskDao.updateDueDate(taskId, cal.timeInMillis, System.currentTimeMillis())
    }

    suspend fun blockTask(taskId: Long, startAt: Long, endAt: Long) {
        taskDao.setTimeBlock(taskId, startAt, endAt, System.currentTimeMillis())
    }

    // Values
    fun observeValues(): Flow<List<ValueEntity>> = valueDao.observeAll()
    suspend fun upsertValue(value: ValueEntity): Long = valueDao.upsert(value)
    suspend fun upsertValue(name: String, color: Int? = null, order: Int = 0): Long =
        valueDao.upsert(ValueEntity(name = name, color = color, order = order))
    suspend fun deleteValue(value: ValueEntity) = valueDao.delete(value)

    // Missions
    fun observeMissions(): Flow<List<MissionEntity>> = missionDao.observeAll()
    fun observeMissionsForValue(valueId: Long): Flow<List<MissionEntity>> = missionDao.observeForValue(valueId)
    suspend fun upsertMission(valueId: Long, title: String, statement: String?): Long =
        missionDao.upsert(MissionEntity(valueId = valueId, title = title, statement = statement))
    suspend fun deleteMission(entity: MissionEntity) = missionDao.delete(entity)

    // Weekly goals
    fun observeWeeklyGoals(weekStart: Long): Flow<List<WeeklyGoalEntity>> =
        kotlinx.coroutines.flow.combine(weeklyGoalDao.observeByWeek(weekStart), activeGoalIdsFlow()) { goals, activeGoalIds ->
            goals.filter { it.goalId == null || it.goalId in activeGoalIds }
        }
    fun observeWeeklyGoalTaskLinks(): Flow<List<WeeklyGoalTaskXrefEntity>> = weeklyGoalTaskXrefDao.observeAll()
    suspend fun setWeeklyGoalTasks(weeklyGoalId: Long, taskIds: List<Long>) {
        val uniqueTaskIds = taskIds.distinct()
        db.withTransaction {
            weeklyGoalTaskXrefDao.deleteByWeeklyGoal(weeklyGoalId)
            if (uniqueTaskIds.isNotEmpty()) {
                // 1タスクは同一週内で1つの今週目標にのみ紐づける運用
                weeklyGoalTaskXrefDao.deleteByTaskIdsExceptWeeklyGoal(weeklyGoalId, uniqueTaskIds)
                uniqueTaskIds.forEach { taskId ->
                    weeklyGoalTaskXrefDao.insert(
                        WeeklyGoalTaskXrefEntity(
                            weeklyGoalId = weeklyGoalId,
                            taskId = taskId
                        )
                    )
                }
            }
        }
    }

    suspend fun createTaskForWeeklyGoal(
        weeklyGoalId: Long,
        goalId: Long,
        title: String,
        note: String? = null,
        dueDate: Long? = null,
        urgency: Int = 1,
        importance: Int = 2,
        estimateMin: Int? = 60,
        xp: Int = 10,
    ): Long = db.withTransaction {
        val resolvedGoalId = when {
            goalDao.getById(goalId) != null -> goalId
            else -> milestoneDao.findGoalIdByMilestoneId(goalId)
        } ?: throw IllegalArgumentException("No linked goal found for id=$goalId when creating task for weeklyGoalId=$weeklyGoalId")

        val taskId = upsertTaskClassified(
            TaskEntity(
                goalId = resolvedGoalId,
                title = title,
                note = note,
                dueDate = dueDate,
                urgency = urgency,
                importance = importance,
                estimateMin = estimateMin,
                xp = xp,
            )
        )
        weeklyGoalTaskXrefDao.deleteByTaskIdsExceptWeeklyGoal(weeklyGoalId, listOf(taskId))
        weeklyGoalTaskXrefDao.insert(
            WeeklyGoalTaskXrefEntity(
                weeklyGoalId = weeklyGoalId,
                taskId = taskId
            )
        )
        taskId
    }

    suspend fun upsertWeeklyGoal(
        weeklyGoalId: Long? = null,
        weekStart: Long,
        roleId: Long,
        goalId: Long?,
        valueId: Long?,
        title: String,
        notes: String?,
        priority: Int = 1,
        status: String = "open",
    ) = db.withTransaction {
        val id = weeklyGoalDao.upsert(
            WeeklyGoalEntity(
                id = weeklyGoalId ?: 0L,
                weekStart = weekStart,
                roleId = roleId,
                goalId = goalId,
                valueId = valueId,
                title = title,
                notes = notes,
                priority = priority,
                status = status
            )
        )
        compassDao.syncGoalBySourceWeeklyGoal(
            weekStart = weekStart,
            weeklyGoalId = id,
            goal = title,
            updatedAt = System.currentTimeMillis(),
        )
        id
    }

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

    suspend fun replaceWeeklyTheme(weekStart: Long, title: String, tagsCsv: String? = null, notes: String? = null): Long =
        db.withTransaction {
            val guidelineId = ensureWeeklyGuideline(weekStart)
            guidelineDao.deleteThemesByGuidelineId(guidelineId)
            weeklyGoalDao.deleteByWeek(weekStart)
            compassDao.deleteByWeek(weekStart)
            guidelineDao.upsertTheme(
                WeeklyThemeEntity(
                    guidelineId = guidelineId,
                    title = title,
                    priority = 1,
                    tagsCsv = tagsCsv,
                    notes = notes,
                )
            )
        }

    suspend fun clearWeeklyThemeAndDerived(weekStart: Long) = db.withTransaction {
        val guidelineId = ensureWeeklyGuideline(weekStart)
        guidelineDao.deleteThemesByGuidelineId(guidelineId)
        weeklyGoalDao.deleteByWeek(weekStart)
        compassDao.deleteByWeek(weekStart)
    }

    suspend fun updateWeeklyTheme(theme: WeeklyThemeEntity) = guidelineDao.upsertTheme(theme.copy(priority = 1))
    suspend fun deleteWeeklyTheme(theme: WeeklyThemeEntity) = guidelineDao.deleteTheme(theme)

    // Compass
    fun observeCompass(weekStart: Long): Flow<List<CompassItemEntity>> = compassDao.observeByWeek(weekStart)
    suspend fun deleteCompassItem(item: CompassItemEntity) = compassDao.delete(item)
    suspend fun upsertCompassItem(
        weekStart: Long,
        roleId: Long,
        goal: String,
        themeTag: String?,
        priority: Int,
        sourceWeeklyGoalId: Long? = null,
    ) =
        db.withTransaction {
            // 役割ごとの最優先アクションは1件運用にする
            compassDao.deleteByWeekAndRole(weekStart, roleId)
            compassDao.upsert(
                CompassItemEntity(
                    weekStart = weekStart,
                    roleId = roleId,
                    goal = goal,
                    themeTag = themeTag,
                    priority = priority,
                    sourceWeeklyGoalId = sourceWeeklyGoalId,
                )
            )
        }

    // Allocation: Guideline -> Compass (theme-driven heuristic)
    suspend fun allocateFromGuideline(weekStart: Long): GuidelineAllocationResult = db.withTransaction {
        val guidelineId = ensureWeeklyGuideline(weekStart)
        val themes = guidelineDao.listThemes(guidelineId)
        val roles = roleDao.getActiveOnce()
        if (themes.isEmpty() || roles.isEmpty()) {
            return@withTransaction GuidelineAllocationResult(
                inserted = 0,
                updated = 0,
                alreadyAligned = 0,
                totalThemes = themes.size,
                rolesConsidered = roles.size,
            )
        }

        val rolesOrdered = roles.sortedWith(compareBy<RoleEntity> { it.order }.thenBy { it.id })
        val existing = compassDao.listByWeek(weekStart)
        val existingLoad = existing.groupBy { it.roleId }.mapValues { it.value.size }
        val incrementalLoad = mutableMapOf<Long, Int>()
        val existingByRole = existing.groupBy { it.roleId }.mapValues { entry ->
            entry.value.sortedWith(compareBy<CompassItemEntity> { it.priority }.thenBy { it.id }).toMutableList()
        }.toMutableMap()

        var inserted = 0
        var updated = 0
        var aligned = 0
        val now = System.currentTimeMillis()
        val sortedThemes = themes.sortedWith(compareBy<WeeklyThemeEntity> { it.priority }.thenBy { it.id })

        for (theme in sortedThemes) {
            val role = selectRoleForTheme(theme, rolesOrdered, existingLoad, incrementalLoad)
            val desiredGoal = buildCompassGoal(theme, role)
            val desiredPriority = theme.priority.coerceAtLeast(1)
            val desiredTag = chooseThemeTag(theme, role)

            val reuseList = existingByRole[role.id]
            val candidate = reuseList?.let { pickExistingCandidate(desiredGoal, desiredTag, role, it) }
            if (candidate != null) {
                val needsUpdate = candidate.goal != desiredGoal ||
                    candidate.priority != desiredPriority ||
                    candidate.themeTag != desiredTag ||
                    candidate.sourceWeeklyGoalId != null
                if (needsUpdate) {
                    val updatedEntity = candidate.copy(
                        goal = desiredGoal,
                        priority = desiredPriority,
                        themeTag = desiredTag,
                        sourceWeeklyGoalId = null,
                        updatedAt = now,
                    )
                    compassDao.upsert(updatedEntity)
                    updated++
                } else {
                    aligned++
                }
            } else {
                val entity = CompassItemEntity(
                    weekStart = weekStart,
                    roleId = role.id,
                    goal = desiredGoal,
                    themeTag = desiredTag,
                    priority = desiredPriority,
                    status = "open",
                    valueId = null,
                    sourceWeeklyGoalId = null,
                    updatedAt = now,
                )
                compassDao.upsert(entity)
                inserted++
            }

            incrementalLoad[role.id] = incrementalLoad.getOrDefault(role.id, 0) + 1
        }

        GuidelineAllocationResult(
            inserted = inserted,
            updated = updated,
            alreadyAligned = aligned,
            totalThemes = themes.size,
            rolesConsidered = roles.size,
        )
    }

    private fun pickExistingCandidate(
        desiredGoal: String,
        desiredTag: String?,
        role: RoleEntity,
        candidates: MutableList<CompassItemEntity>,
    ): CompassItemEntity? {
        if (candidates.isEmpty()) return null
        val goalKey = normalizeGoalKey(desiredGoal)
        val matchIndex = candidates.indexOfFirst {
            normalizeGoalKey(it.goal) == goalKey || (!desiredTag.isNullOrBlank() && it.themeTag == desiredTag)
        }
        val placeholderIndex = candidates.indexOfFirst {
            it.goal.contains("配分") || it.goal.contains(role.name, ignoreCase = true)
        }
        val index = when {
            matchIndex >= 0 -> matchIndex
            placeholderIndex >= 0 -> placeholderIndex
            else -> 0
        }
        return candidates.removeAt(index)
    }

    private fun selectRoleForTheme(
        theme: WeeklyThemeEntity,
        roles: List<RoleEntity>,
        existingLoad: Map<Long, Int>,
        incrementalLoad: Map<Long, Int>,
    ): RoleEntity {
        val tags = (parseThemeTags(theme.tagsCsv) + parseThemeTags(theme.notes)).distinct()
        var best = roles.first()
        var bestScore = Int.MIN_VALUE
        var bestLoad = existingLoad.getOrDefault(best.id, 0) + incrementalLoad.getOrDefault(best.id, 0)
        for (role in roles) {
            val load = existingLoad.getOrDefault(role.id, 0) + incrementalLoad.getOrDefault(role.id, 0)
            var score = 100 - load * 15 - role.order * 2
            if (tags.isEmpty()) score += 5
            if (tags.any { role.name.contains(it, ignoreCase = true) }) score += 60
            if (tags.any { role.category.contains(it, ignoreCase = true) }) score += 25
            val icon = role.icon
            if (!icon.isNullOrBlank() && tags.any { icon.contains(it, ignoreCase = true) }) score += 10
            if (theme.title.contains(role.name, ignoreCase = true)) score += 35
            if (!theme.notes.isNullOrBlank() && theme.notes.contains(role.name, ignoreCase = true)) score += 15
            if (theme.priority <= 1) score += 3
            if (score > bestScore ||
                (score == bestScore && load < bestLoad) ||
                (score == bestScore && load == bestLoad && role.order < best.order) ||
                (score == bestScore && load == bestLoad && role.order == best.order && role.id < best.id)
            ) {
                best = role
                bestScore = score
                bestLoad = load
            }
        }
        return best
    }

    private fun parseThemeTags(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(',', '/', '|', '・', '、', '　')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { it.lowercase(Locale.ROOT) }
    }

    private fun buildCompassGoal(theme: WeeklyThemeEntity, role: RoleEntity): String {
        val base = theme.title.trim()
        return if (base.contains(role.name, ignoreCase = true)) base else "${role.name}: $base"
    }

    private fun chooseThemeTag(theme: WeeklyThemeEntity, role: RoleEntity): String {
        val explicit = theme.tagsCsv?.trim()
        if (!explicit.isNullOrEmpty()) return explicit
        return role.name
    }

    private fun normalizeGoalKey(text: String): String = text.trim().lowercase(Locale.ROOT)
    // Summarize: Compass -> Guideline (tags + TF-IDF clustering)
    suspend fun summarizeFromCompass(weekStart: Long) = db.withTransaction {
        val guidelineId = ensureWeeklyGuideline(weekStart)
        val compassItems = compassDao.listByWeek(weekStart)
        val candidates = compassThemeSummarizer.summarize(compassItems)

        guidelineDao.deleteThemesByGuidelineId(guidelineId)
        if (candidates.isEmpty()) {
            upsertWeeklyTheme(guidelineId, title = "今週のテーマ候補", priority = 1)
            return@withTransaction
        }

        candidates.forEachIndexed { index, candidate ->
            upsertWeeklyTheme(
                guidelineId = guidelineId,
                title = candidate.title,
                priority = index + 1,
                tagsCsv = candidate.tagsCsv,
                notes = "score=${"%.4f".format(Locale.US, candidate.score)}",
            )
        }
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
        return observePendingTasks().map { list ->
            list.filter { t ->
                val due = t.dueDate
                (due != null && due >= monthStart && due < monthEnd) || (due == null && t.importance >= 2)
            }.sortedWith(compareBy<TaskEntity> { it.dueDate == null }.thenBy { it.dueDate ?: Long.MAX_VALUE })
        }
    }

    // Monthly milestones
    fun observeMilestones(planId: Long): Flow<List<MonthlyMilestoneEntity>> = milestoneDao.observeForPlan(planId)
    suspend fun upsertMilestone(
        planId: Long,
        title: String,
        startDate: Long?,
        dueDate: Long?,
        goalId: Long?,
        roleId: Long?,
        milestoneId: Long? = null,
    ): Long = db.withTransaction {
        val linkedGoalId = when (goalId) {
            null -> goalDao.upsert(GoalEntity(title = title, targetDate = dueDate))
            else -> {
                val linked = goalDao.getById(goalId)
                if (linked != null) {
                    // Use UPDATE (not REPLACE) so child tasks are not cascade-deleted.
                    goalDao.update(linked.copy(title = title, targetDate = dueDate))
                    goalId
                } else {
                    goalDao.upsert(GoalEntity(title = title, targetDate = dueDate))
                }
            }
        }
        milestoneDao.upsert(
            MonthlyMilestoneEntity(
                id = milestoneId ?: 0L,
                monthlyPlanId = planId,
                goalId = linkedGoalId,
                roleId = roleId,
                startDate = startDate,
                title = title,
                dueDate = dueDate,
            )
        )
    }
    suspend fun deleteMilestone(entity: MonthlyMilestoneEntity) = milestoneDao.delete(entity)
    suspend fun archiveMilestone(entity: MonthlyMilestoneEntity, archived: Boolean = true) = db.withTransaction {
        entity.goalId?.let { goalId ->
            goalDao.setArchived(goalId, archived)
        }
    }
    suspend fun deleteMilestoneCascade(entity: MonthlyMilestoneEntity) = db.withTransaction {
        milestoneDao.delete(entity)
        entity.goalId?.let { goalId ->
            weeklyGoalDao.deleteByGoalId(goalId)
            goalDao.getById(goalId)?.let { linkedGoal ->
                goalDao.delete(linkedGoal)
            }
        }
    }

    suspend fun ensureMonthlyPlan(monthStart: Long): Long {
        val existing = monthlyPlanDao.getByMonth(monthStart)
        return existing?.id ?: monthlyPlanDao.upsert(MonthlyPlanEntity(monthStart = monthStart, focusText = null, notes = null))
    }

    // Breadcrumb helper (Task -> Goal -> Mission -> Value)
    data class Breadcrumb(val goalTitle: String?, val missionTitle: String?, val valueName: String?)
    suspend fun breadcrumbForTask(task: TaskEntity): Breadcrumb {
        val goal = goalDao.getById(task.goalId)
        val mission = goal?.missionId?.let { missionDao.getById(it) }
        // Best-effort: value name omitted in this sync path; UI can join via cached lists
        return Breadcrumb(goal?.title, mission?.title, null)
    }
}

