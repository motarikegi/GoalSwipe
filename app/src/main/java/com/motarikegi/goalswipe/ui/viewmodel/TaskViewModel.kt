@file:Suppress("unused", "RedundantQualifierName", "RemoveRedundantQualifierName")

package com.motarikegi.goalswipe.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.TaskRepository
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.data.entity.RoleEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGoalEntity
import com.motarikegi.goalswipe.data.entity.ValueEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGuidelineEntity
import com.motarikegi.goalswipe.data.entity.WeeklyThemeEntity
import com.motarikegi.goalswipe.data.entity.CompassItemEntity
import com.motarikegi.goalswipe.data.entity.MissionEntity
import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.RoleValueXrefEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGoalTaskXrefEntity
import com.motarikegi.goalswipe.ui.gantt.GanttRow
import com.motarikegi.goalswipe.ui.gantt.buildMonthlyGanttBars
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar

data class MilestoneWithTasks(
    val milestone: MonthlyMilestoneEntity,
    val tasks: List<TaskEntity>
)

data class MonthlyUiState(
    val milestones: List<MilestoneWithTasks> = emptyList(),
    val ganttRows: List<GanttRow> = emptyList(),
    val dayCount: Int = 0,
    val isLoading: Boolean = false,
    val loadError: String? = null
)

class TaskViewModel(private val repository: TaskRepository) : ViewModel() {
    // Expose flows for UI
    val goals: Flow<List<GoalEntity>> = repository.observeGoals()
    val pendingTasks: Flow<List<TaskEntity>> = repository.observePendingTasks()
    val completedTasks: Flow<List<TaskEntity>> = repository.observeCompletedTasks()
    val archivedGoals: Flow<List<GoalEntity>> = repository.observeArchivedGoals()
    val totalXp: Flow<Int> = repository.observeTotalXp()
    val todaySummary = repository.observeTodaySummary()
    val roles: Flow<List<RoleEntity>> = repository.observeRoles()
    fun repositoryValues(): Flow<List<ValueEntity>> = repository.observeValues()
    fun missions(): Flow<List<MissionEntity>> = repository.observeMissions()
    fun weeklyGuideline(weekStart: Long): Flow<WeeklyGuidelineEntity?> = repository.observeWeeklyGuideline(weekStart)
    fun weeklyThemes(guidelineId: Long): Flow<List<WeeklyThemeEntity>> = repository.observeWeeklyThemes(guidelineId)
    fun compass(weekStart: Long): Flow<List<CompassItemEntity>> = repository.observeCompass(weekStart)
    fun weeklyGoals(weekStart: Long): Flow<List<WeeklyGoalEntity>> = repository.observeWeeklyGoals(weekStart)
    fun weeklyGoalTaskLinks(): Flow<List<WeeklyGoalTaskXrefEntity>> = repository.observeWeeklyGoalTaskLinks()
    fun weeklyQ2Ratio(weekStart: Long): Flow<Float> = repository.observeWeeklyQ2Ratio(weekStart)

    // Quadrant cards
    val q1Card = repository.observeQ1Card()
    val q2Card = repository.observeQ2Card()
    val q3Card = repository.observeQ3Card()
    val q4Card = repository.observeQ4Card()

    fun quadrantList(quadrant: Int): Flow<List<TaskEntity>> = repository.observeQuadrantList(quadrant)

    fun addGoal(title: String, description: String? = null, priority: Int = 0, targetDate: Long? = null) {
        viewModelScope.launch {
            try {
                Log.d("GoalSwipe", "VM addGoal: title=$title, targetDate=$targetDate")
                val id = repository.upsertGoal(
                    GoalEntity(title = title, description = description, priority = priority, targetDate = targetDate)
                )
                Log.d("GoalSwipe", "VM addGoal inserted id=$id")
            } catch (t: Throwable) {
                Log.e("GoalSwipe", "VM addGoal failed", t)
            }
        }
    }

    fun addTask(
        goalId: Long,
        title: String,
        note: String? = null,
        priority: Int = 0,
        dueDate: Long? = null,
        startAt: Long? = null,
        endAt: Long? = null,
        xp: Int = 10,
    ) {
        viewModelScope.launch {
            try {
                Log.d("GoalSwipe", "VM addTask: goalId=$goalId, title=$title, dueDate=$dueDate, startAt=$startAt, endAt=$endAt, xp=$xp")
                val id = repository.upsertTask(
                    TaskEntity(goalId = goalId, title = title, note = note, priority = priority, dueDate = dueDate, start = startAt, end = endAt, xp = xp)
                )
                Log.d("GoalSwipe", "VM addTask inserted id=$id")
            } catch (t: Throwable) {
                Log.e("GoalSwipe", "VM addTask failed", t)
            }
        }
    }

    fun addTaskClassified(
        goalId: Long,
        title: String,
        note: String? = null,
        priority: Int = 0,
        dueDate: Long? = null,
        xp: Int = 10,
        urgency: Int = 1,
        importance: Int = 1,
        estimateMin: Int? = null,
    ) {
        viewModelScope.launch {
            try {
                Log.d("GoalSwipe", "VM addTaskClassified: goalId=$goalId, title=$title, dueDate=$dueDate, xp=$xp, u=$urgency, i=$importance, est=$estimateMin")
                val id = repository.upsertTaskClassified(
                    TaskEntity(
                        goalId = goalId,
                        title = title,
                        note = note,
                        priority = priority,
                        dueDate = dueDate,
                        xp = xp,
                        urgency = urgency,
                        importance = importance,
                        estimateMin = estimateMin,
                    )
                )
                Log.d("GoalSwipe", "VM addTaskClassified inserted id=$id")
            } catch (t: Throwable) {
                Log.e("GoalSwipe", "VM addTaskClassified failed", t)
            }
        }
    }

    fun updateTask(task: TaskEntity) {
        viewModelScope.launch {
            try {
                repository.upsertTask(task)
            } catch (t: Throwable) {
                Log.e("GoalSwipe", "VM updateTask failed", t)
            }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            try {
                repository.deleteTask(task)
            } catch (t: Throwable) {
                Log.e("GoalSwipe", "VM deleteTask failed", t)
            }
        }
    }

    fun setTaskAbc(taskId: Long, abc: String) {
        viewModelScope.launch { repository.setTaskAbc(taskId, abc) }
    }

    fun bumpTaskOrder(taskId: Long, delta: Int) {
        viewModelScope.launch { repository.bumpTaskOrder(taskId, delta) }
    }

    fun upsertRole(name: String, color: Int? = null, order: Int = 0) {
        viewModelScope.launch { repository.upsertRole(RoleEntity(name = name, color = color, order = order)) }
    }

    fun upsertRole(role: RoleEntity) {
        viewModelScope.launch { repository.upsertRole(role) }
    }

    fun archiveRole(id: Long, archived: Boolean) {
        viewModelScope.launch { repository.archiveRole(id, archived) }
    }

    fun reorderRole(id: Long, newOrder: Int) {
        viewModelScope.launch { repository.reorderRole(id, newOrder) }
    }

    suspend fun isRoleNameDuplicate(name: String): Boolean = repository.isRoleNameDuplicate(name)
    fun roleValueLinks(): Flow<List<RoleValueXrefEntity>> = repository.observeRoleValueLinks()
    fun setRoleValues(roleId: Long, valueIds: List<Long>) {
        viewModelScope.launch { repository.setRoleValues(roleId, valueIds) }
    }

    fun upsertValue(value: ValueEntity) {
        viewModelScope.launch { repository.upsertValue(value) }
    }

    fun deleteValue(value: ValueEntity) {
        viewModelScope.launch { repository.deleteValue(value) }
    }

    fun upsertCompassItem(
        weekStart: Long,
        roleId: Long,
        goal: String,
        themeTag: String?,
        priority: Int = 1,
        sourceWeeklyGoalId: Long? = null,
    ) {
        viewModelScope.launch {
            repository.upsertCompassItem(weekStart, roleId, goal, themeTag, priority, sourceWeeklyGoalId)
        }
    }

    fun archiveGoal(id: Long, archived: Boolean) {
        viewModelScope.launch {
            try {
                repository.archiveGoal(id, archived)
            } catch (t: Throwable) {
                Log.e("GoalSwipe", "VM archiveGoal failed", t)
            }
        }
    }

    fun deleteCompassItem(item: CompassItemEntity) {
        viewModelScope.launch { repository.deleteCompassItem(item) }
    }

    fun upsertWeeklyGoal(
        weeklyGoalId: Long? = null,
        weekStart: Long,
        roleId: Long,
        goalId: Long?,
        valueId: Long?,
        title: String,
        notes: String?,
        priority: Int,
        status: String,
    ) {
        viewModelScope.launch {
            repository.upsertWeeklyGoal(
                weeklyGoalId = weeklyGoalId,
                weekStart = weekStart,
                roleId = roleId,
                goalId = goalId,
                valueId = valueId,
                title = title,
                notes = notes,
                priority = priority,
                status = status
            )
        }
    }

    fun setWeeklyGoalTasks(weeklyGoalId: Long, taskIds: List<Long>) {
        viewModelScope.launch { repository.setWeeklyGoalTasks(weeklyGoalId, taskIds) }
    }

    fun createTaskForWeeklyGoal(
        weeklyGoalId: Long,
        goalId: Long,
        title: String,
        note: String? = null,
        dueDate: Long? = null,
        urgency: Int = 1,
        importance: Int = 2,
        estimateMin: Int? = 60,
        xp: Int = 10,
    ) {
        viewModelScope.launch {
            try {
                repository.createTaskForWeeklyGoal(
                    weeklyGoalId = weeklyGoalId,
                    goalId = goalId,
                    title = title,
                    note = note,
                    dueDate = dueDate,
                    urgency = urgency,
                    importance = importance,
                    estimateMin = estimateMin,
                    xp = xp,
                )
            } catch (t: Throwable) {
                Log.e("GoalSwipe", "VM createTaskForWeeklyGoal failed", t)
            }
        }
    }

    fun allocateFromGuideline(weekStart: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.allocateFromGuideline(weekStart)
            } catch (t: Throwable) {
                Log.e("GoalSwipe", "VM allocateFromGuideline failed", t)
            }
        }
    }

    fun ensureWeeklyGuideline(weekStart: Long) {
        viewModelScope.launch(Dispatchers.IO) { repository.ensureWeeklyGuideline(weekStart) }
    }

    fun upsertWeeklyTheme(guidelineId: Long, title: String, priority: Int, tagsCsv: String?, notes: String?) {
        viewModelScope.launch { repository.upsertWeeklyTheme(guidelineId, title, priority, tagsCsv, notes) }
    }

    fun replaceWeeklyTheme(weekStart: Long, title: String, tagsCsv: String?, notes: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.replaceWeeklyTheme(weekStart, title, tagsCsv, notes)
            repository.allocateFromGuideline(weekStart)
        }
    }

    fun clearWeeklyThemeAndDerived(weekStart: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearWeeklyThemeAndDerived(weekStart)
        }
    }

    fun updateWeeklyTheme(theme: WeeklyThemeEntity) {
        viewModelScope.launch { repository.updateWeeklyTheme(theme) }
    }

    fun deleteWeeklyTheme(theme: WeeklyThemeEntity) {
        viewModelScope.launch { repository.deleteWeeklyTheme(theme) }
    }

    fun saveJournal(dateStart: Long, body: String) {
        viewModelScope.launch { repository.upsertJournal(dateStart, body) }
    }

    fun setTaskStatus(taskId: Long, status: String) {
        viewModelScope.launch { repository.setTaskStatus(taskId, status) }
    }

    fun forwardTask(taskId: Long, days: Int = 1) {
        viewModelScope.launch { repository.forwardTask(taskId, days) }
    }

    fun blockTask(taskId: Long, startAt: Long, endAt: Long) {
        viewModelScope.launch { repository.blockTask(taskId, startAt, endAt) }
    }

    fun addMission(valueId: Long, title: String, statement: String?) {
        viewModelScope.launch { repository.upsertMission(valueId, title, statement) }
    }

    // Milestones
    fun addMilestone(planId: Long, title: String, startDate: Long?, dueDate: Long?, goalId: Long?, roleId: Long?) {
        viewModelScope.launch { repository.upsertMilestone(planId, title, startDate, dueDate, goalId, roleId) }
    }

    fun updateMilestone(milestone: MonthlyMilestoneEntity, title: String, startDate: Long?, dueDate: Long?, roleId: Long?) {
        viewModelScope.launch {
            repository.upsertMilestone(
                milestoneId = milestone.id,
                planId = milestone.monthlyPlanId,
                title = title,
                startDate = startDate,
                dueDate = dueDate,
                goalId = milestone.goalId,
                roleId = roleId,
            )
        }
    }

    fun archiveMilestone(milestone: MonthlyMilestoneEntity, archived: Boolean = true) {
        viewModelScope.launch { repository.archiveMilestone(milestone, archived) }
    }

    fun deleteMilestone(milestone: MonthlyMilestoneEntity) {
        viewModelScope.launch { repository.deleteMilestoneCascade(milestone) }
    }

    // Monthly UI Logic
    private val _monthlyMonthStart = MutableStateFlow(currentMonthStart())
    val monthlyMonthStart = _monthlyMonthStart.asStateFlow()

    private val _filterOpenOnly = MutableStateFlow(true)
    val filterOpenOnly = _filterOpenOnly.asStateFlow()

    private val _filterDueThisMonthOnly = MutableStateFlow(true)
    val filterDueThisMonthOnly = _filterDueThisMonthOnly.asStateFlow()

    fun setMonthlyMonth(monthStart: Long) {
        _monthlyMonthStart.value = monthStart
    }

    fun setFilterOpenOnly(value: Boolean) {
        _filterOpenOnly.value = value
    }

    fun setFilterDueThisMonthOnly(value: Boolean) {
        _filterDueThisMonthOnly.value = value
    }

    val monthlyUiState: StateFlow<MonthlyUiState> = combine(
        _monthlyMonthStart,
        _filterOpenOnly,
        _filterDueThisMonthOnly
    ) { monthStart, openOnly, dueThisMonthOnly ->
        Triple(monthStart, openOnly, dueThisMonthOnly)
    }.flatMapLatest { (monthStart, openOnly, dueThisMonthOnly) ->
        val monthEnd = Calendar.getInstance().apply {
            timeInMillis = monthStart
            add(Calendar.MONTH, 1)
        }.timeInMillis

        val dayCount = Instant.ofEpochMilli(monthStart)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .lengthOfMonth()

        flow {
            val planId = repository.ensureMonthlyPlan(monthStart)
            emit(planId)
        }.flatMapLatest { planId ->
            combine(
                repository.observeGoals(),
                repository.observePendingTasks(),
                repository.observeCompletedTasks(),
                repository.observeMilestones(planId)
            ) { goals, pending, completed, milestones ->
                val activeGoalIds = goals.map { it.id }.toSet()
                val visibleMilestones = milestones.filter { it.goalId == null || it.goalId in activeGoalIds }

                val allTasks = (pending + completed).distinctBy { it.id }

                val milestonesWithTasks = visibleMilestones.map { milestone ->
                    val linkedTasks = allTasks.filter { task ->
                        isTaskLinkedToMilestone(task, milestone)
                    }.filter { task ->
                        val isOpenMatch = !openOnly || !task.isCompleted
                        val isDueMatch = !dueThisMonthOnly || isTaskDueInMonth(task, monthStart, monthEnd)
                        isOpenMatch && isDueMatch
                    }.sortedWith(
                        compareBy<TaskEntity> { taskSortAnchor(it, milestone.dueDate) == null }
                            .thenBy { taskSortAnchor(it, milestone.dueDate) ?: Long.MAX_VALUE }
                            .thenBy { it.id }
                    )
                    MilestoneWithTasks(milestone, linkedTasks)
                }

                val tasksForGantt = visibleMilestones.associate { milestone ->
                    val linkedTasks = allTasks.filter { task -> isTaskLinkedToMilestone(task, milestone) }
                    milestone.id to linkedTasks
                }

                val ganttRows = buildMonthlyGanttBars(
                    milestones = visibleMilestones,
                    tasksByMilestoneId = tasksForGantt,
                    monthStart = monthStart,
                    monthEndExclusive = monthEnd
                )

                MonthlyUiState(
                    milestones = milestonesWithTasks,
                    ganttRows = ganttRows,
                    dayCount = dayCount,
                    isLoading = false
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MonthlyUiState(isLoading = true))

    private fun currentMonthStart(): Long {
        return LocalDate.now().withDayOfMonth(1)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    private fun isTaskDueInMonth(task: TaskEntity, monthStart: Long, monthEnd: Long): Boolean {
        val due = task.dueDate ?: return false
        return due in monthStart until monthEnd
    }

    private fun isTaskLinkedToMilestone(task: TaskEntity, milestone: MonthlyMilestoneEntity): Boolean {
        val milestoneGoalId = milestone.goalId
        if (milestoneGoalId != null) {
            return task.goalId == milestoneGoalId || task.linkedGoalId == milestoneGoalId
        }
        return milestone.roleId != null && task.roleId == milestone.roleId
    }

    private fun taskSortAnchor(task: TaskEntity, fallbackDueDate: Long?): Long? {
        val points = listOfNotNull(task.start, task.dueDate, task.end, fallbackDueDate)
        return points.minOrNull()
    }

    suspend fun ensureMonthlyPlan(monthStart: Long): Long = repository.ensureMonthlyPlan(monthStart)

    fun observeMilestones(planId: Long): Flow<List<MonthlyMilestoneEntity>> =
        repository.observeMilestones(planId)

    fun monthlyMaster(monthStart: Long): Flow<List<TaskEntity>> =
        repository.observeMonthlyMaster(monthStart)

    fun completeTask(taskId: Long) {
        viewModelScope.launch { repository.completeTask(taskId) }
    }

    fun markIncomplete(taskId: Long) {
        viewModelScope.launch { repository.markIncomplete(taskId) }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val db = AppDatabase.getInstance(context)
                val repo = TaskRepository(db)
                return TaskViewModel(repo) as T
            }
        }
    }
}
