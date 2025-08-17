package com.motarikegi.goalswipe.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.TaskRepository
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class TaskViewModel(private val repository: TaskRepository) : ViewModel() {
    // Expose flows for UI
    val goals: Flow<List<GoalEntity>> = repository.observeGoals()
    val pendingTasks: Flow<List<TaskEntity>> = repository.observePendingTasks()
    val totalXp: Flow<Int> = repository.observeTotalXp()
    val todaySummary = repository.observeTodaySummary()

    fun addGoal(title: String, description: String? = null, priority: Int = 0, targetDate: Long? = null) {
        viewModelScope.launch {
            repository.upsertGoal(
                GoalEntity(title = title, description = description, priority = priority, targetDate = targetDate)
            )
        }
    }

    fun addTask(goalId: Long, title: String, note: String? = null, priority: Int = 0, dueDate: Long? = null, xp: Int = 10) {
        viewModelScope.launch {
            repository.upsertTask(
                TaskEntity(goalId = goalId, title = title, note = note, priority = priority, dueDate = dueDate, xp = xp)
            )
        }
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

