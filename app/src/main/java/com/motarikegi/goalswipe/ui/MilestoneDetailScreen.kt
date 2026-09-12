@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.ui.gantt.formatDate
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import java.util.Calendar

@Composable
fun MilestoneDetailScreen(
    viewModel: TaskViewModel,
    milestoneId: Long,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val monthStart = remember { detailMonthStartMillis() }
    var planId by remember { mutableStateOf<Long?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(monthStart) {
        runCatching { viewModel.ensureMonthlyPlan(monthStart) }
            .onSuccess {
                planId = it
                loadError = null
            }
            .onFailure { t ->
                Log.e("GoalSwipe", "MilestoneDetail ensureMonthlyPlan failed", t)
                loadError = t.message ?: t.javaClass.simpleName
            }
    }

    val milestones: State<List<MonthlyMilestoneEntity>> =
        produceState(initialValue = emptyList(), key1 = planId) {
            if (planId != null) {
                try {
                    viewModel.observeMilestones(planId!!).collect { value = it }
                    loadError = null
                } catch (t: Throwable) {
                    Log.e("GoalSwipe", "MilestoneDetail observeMilestones failed", t)
                    loadError = t.message ?: t.javaClass.simpleName
                    value = emptyList()
                }
            } else {
                value = emptyList()
            }
        }

    val goals = viewModel.goals.collectAsState(initial = emptyList())
    val pendingTasks = viewModel.pendingTasks.collectAsState(initial = emptyList())
    val completedTasks = viewModel.completedTasks.collectAsState(initial = emptyList())

    val milestone = remember(milestones.value, milestoneId) {
        milestones.value.firstOrNull { it.id == milestoneId }
    }
    val availableGoalIds = remember(goals.value) { goals.value.map { it.id }.toSet() }
    val selectedMilestoneGoalId = remember(milestone, availableGoalIds) {
        defaultGoalIdForMilestone(milestone = milestone, availableGoalIds = availableGoalIds)
    }
    val allTasks = remember(pendingTasks.value, completedTasks.value) {
        (pendingTasks.value + completedTasks.value).distinctBy { it.id }
    }
    val linkedTasks = remember(allTasks, selectedMilestoneGoalId) {
        if (selectedMilestoneGoalId == null) {
            emptyList()
        } else {
            allTasks.filter { it.goalId == selectedMilestoneGoalId }
                .sortedWith(
                    compareBy<TaskEntity> { it.isCompleted }
                        .thenBy { it.dueDate ?: Long.MAX_VALUE }
                        .thenBy { it.id }
                )
        }
    }

    var newTaskTitle by remember(milestoneId) { mutableStateOf("") }
    var newTaskNote by remember(milestoneId) { mutableStateOf("") }
    var dueDateMillis by remember(milestoneId, milestone?.dueDate) { mutableStateOf(milestone?.dueDate) }
    var selectedGoalId by remember(milestoneId, selectedMilestoneGoalId) { mutableStateOf(selectedMilestoneGoalId) }
    var showDueDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(selectedMilestoneGoalId) {
        if (selectedMilestoneGoalId != null) {
            selectedGoalId = selectedMilestoneGoalId
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("マイルストーン詳細") },
                navigationIcon = {
                    if (onBack != null) TextButton(onClick = onBack) { Text("戻る") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            loadError?.let { error ->
                item {
                    Card {
                        Text(
                            "読み込みエラー: $error",
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                if (milestone == null) {
                    Text("対象のマイルストーンが見つかりませんでした。", color = MaterialTheme.colorScheme.error)
                } else {
                    Text(milestone.title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "開始: ${milestone.startDate?.let { formatDate(it) } ?: "未設定"} / 期限: ${milestone.dueDate?.let { formatDate(it) } ?: "未設定"}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (milestone != null) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("このマイルストーンにタスクを追加", style = MaterialTheme.typography.titleMedium)

                            if (selectedMilestoneGoalId != null) {
                                val title = goals.value.firstOrNull { it.id == selectedMilestoneGoalId }?.title ?: "未設定"
                                Text("紐づけ先: $title（自動設定）", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Text("紐づけ先を選択")
                                goals.value.forEach { goal ->
                                    FilterChip(
                                        selected = selectedGoalId == goal.id,
                                        onClick = { selectedGoalId = goal.id },
                                        label = { Text(goal.title) },
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = newTaskTitle,
                                onValueChange = { newTaskTitle = it },
                                label = { Text("タスク名") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newTaskNote,
                                onValueChange = { newTaskNote = it },
                                label = { Text("メモ（任意）") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("期限: ${dueDateMillis?.let { formatDate(it) } ?: "未設定"}")
                                TextButton(onClick = { showDueDatePicker = true }) { Text("選択") }
                                TextButton(onClick = { dueDateMillis = null }) { Text("クリア") }
                            }

                            TextButton(
                                enabled = newTaskTitle.isNotBlank() && selectedGoalId != null,
                                onClick = {
                                    val goalId = selectedGoalId ?: return@TextButton
                                    viewModel.addTaskClassified(
                                        goalId = goalId,
                                        title = newTaskTitle.trim(),
                                        note = newTaskNote.ifBlank { null },
                                        dueDate = dueDateMillis,
                                        urgency = 1,
                                        importance = 1,
                                    )
                                    newTaskTitle = ""
                                    newTaskNote = ""
                                }
                            ) { Text("追加") }
                        }
                    }
                }

                item {
                    Text("紐づくタスク (${linkedTasks.size})", style = MaterialTheme.typography.titleMedium)
                }

                if (linkedTasks.isEmpty()) {
                    item {
                        Text("まだタスクがありません。", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(linkedTasks, key = { "detail-task-${it.id}" }) { task ->
                        androidx.compose.material3.ListItem(
                            headlineContent = { Text(task.title) },
                            supportingContent = {
                                Text(
                                    "期限: ${task.dueDate?.let { formatDate(it) } ?: "未設定"} / 状態: ${if (task.isCompleted) "完了" else "未完了"}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        )
                        HorizontalDivider()
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showDueDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dueDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dueDateMillis = state.selectedDateMillis
                    showDueDatePicker = false
                }) { Text("決定") }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text("閉じる") }
            }
        ) { DatePicker(state = state) }
    }
}

private fun detailMonthStartMillis(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}
