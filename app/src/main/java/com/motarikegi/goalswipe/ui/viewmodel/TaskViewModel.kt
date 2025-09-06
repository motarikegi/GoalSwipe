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
import com.motarikegi.goalswipe.data.entity.WeeklyCompassItemEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGoalEntity
import com.motarikegi.goalswipe.data.entity.ValueEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGuidelineEntity
import com.motarikegi.goalswipe.data.entity.WeeklyThemeEntity
import com.motarikegi.goalswipe.data.entity.CompassItemEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskViewModel(private val repository: TaskRepository) : ViewModel() {
    // Expose flows for UI
    val goals: Flow<List<GoalEntity>> = repository.observeGoals()
    val pendingTasks: Flow<List<TaskEntity>> = repository.observePendingTasks()
    val totalXp: Flow<Int> = repository.observeTotalXp()
    val todaySummary = repository.observeTodaySummary()
    val roles: Flow<List<RoleEntity>> = repository.observeRoles()
    fun repositoryValues(): Flow<List<ValueEntity>> = repository.observeValues()
    fun weeklyGuideline(weekStart: Long): Flow<WeeklyGuidelineEntity?> = repository.observeWeeklyGuideline(weekStart)
    fun weeklyThemes(guidelineId: Long): Flow<List<WeeklyThemeEntity>> = repository.observeWeeklyThemes(guidelineId)
    fun compass(weekStart: Long): Flow<List<CompassItemEntity>> = repository.observeCompass(weekStart)
    fun weeklyCompass(weekStart: Long): Flow<List<WeeklyCompassItemEntity>> = repository.observeWeeklyCompass(weekStart)
    fun weeklyGoals(weekStart: Long): Flow<List<WeeklyGoalEntity>> = repository.observeWeeklyGoals(weekStart)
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
        xp: Int = 10,
    ) {
        viewModelScope.launch {
            try {
                Log.d("GoalSwipe", "VM addTask: goalId=$goalId, title=$title, dueDate=$dueDate, xp=$xp")
                val id = repository.upsertTask(
                    TaskEntity(goalId = goalId, title = title, note = note, priority = priority, dueDate = dueDate, xp = xp)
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

    // Franklin additions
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

    fun upsertWeeklyCompassItem(weekStart: Long, roleId: Long, goal: String, notes: String?) {
        viewModelScope.launch { repository.upsertWeeklyCompassItem(WeeklyCompassItemEntity(weekStart = weekStart, roleId = roleId, goal = goal, notes = notes)) }
    }

    fun upsertCompassItem(weekStart: Long, roleId: Long, goal: String, themeTag: String?, priority: Int = 1) {
        viewModelScope.launch { repository.upsertCompassItem(weekStart, roleId, goal, themeTag, priority) }
    }

    fun upsertWeeklyGoal(
        weekStart: Long,
        roleId: Long,
        valueId: Long?,
        title: String,
        notes: String?,
        priority: Int,
        status: String,
    ) {
        viewModelScope.launch { repository.upsertWeeklyGoal(weekStart, roleId, valueId, title, notes, priority, status) }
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

    // summarizeFromCompass removed: feature deprecated/removed

    fun ensureWeeklyGuideline(weekStart: Long) {
        viewModelScope.launch(Dispatchers.IO) { repository.ensureWeeklyGuideline(weekStart) }
    }

    fun upsertWeeklyTheme(guidelineId: Long, title: String, priority: Int, tagsCsv: String?, notes: String?) {
        viewModelScope.launch { repository.upsertWeeklyTheme(guidelineId, title, priority, tagsCsv, notes) }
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

    fun delegateTask(taskId: Long, to: String) {
        viewModelScope.launch { repository.delegateTask(taskId, to) }
    }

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
