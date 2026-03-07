@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import java.util.Calendar

@Composable
fun MonthlyScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onOpenMilestoneManager: (() -> Unit)? = null,
) {
    val monthStart = remember { monthStartMillis() }
    var planId by remember { mutableStateOf<Long?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(monthStart) {
        runCatching { viewModel.ensureMonthlyPlan(monthStart) }
            .onSuccess {
                planId = it
                loadError = null
            }
            .onFailure { t ->
                Log.e("GoalSwipe", "MonthlyScreen ensureMonthlyPlan failed", t)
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
                    Log.e("GoalSwipe", "MonthlyScreen observeMilestones failed", t)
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
    val activeGoalIds = remember(goals.value) { goals.value.map { it.id }.toSet() }
    val visibleMilestones = remember(milestones.value, activeGoalIds) {
        milestones.value.filter { it.goalId == null || it.goalId in activeGoalIds }
    }

    val monthEnd = remember(monthStart) {
        Calendar.getInstance().apply {
            timeInMillis = monthStart
            add(Calendar.MONTH, 1)
        }.timeInMillis
    }
    val milestoneGoalIds = remember(visibleMilestones) {
        visibleMilestones.mapNotNull { it.goalId }.toSet()
    }
    val milestoneDueByGoalId = remember(visibleMilestones) {
        visibleMilestones.mapNotNull { milestone ->
            milestone.goalId?.let { it to milestone.dueDate }
        }.toMap()
    }

    var openOnly by remember { mutableStateOf(true) }
    var dueThisMonthOnly by remember { mutableStateOf(true) }

    val allTasks = remember(pendingTasks.value, completedTasks.value) {
        (pendingTasks.value + completedTasks.value).distinctBy { it.id }
    }
    val displayTasks = remember(
        allTasks,
        openOnly,
        dueThisMonthOnly,
        milestoneGoalIds,
        milestoneDueByGoalId,
        monthStart,
        monthEnd
    ) {
        allTasks.filter { task ->
            val linkedToMilestone = task.goalId in milestoneGoalIds
            val effectiveDue = task.dueDate ?: milestoneDueByGoalId[task.goalId]
            val inMonth = effectiveDue?.let { it in monthStart until monthEnd } == true
            linkedToMilestone && (!openOnly || !task.isCompleted) && (!dueThisMonthOnly || inMonth)
        }
    }
    val displayTasksByGoalId = remember(displayTasks) {
        displayTasks.groupBy { it.goalId }.mapValues { (_, tasks) ->
            tasks.sortedWith(
                compareBy<TaskEntity> { it.dueDate == null }
                    .thenBy { it.dueDate ?: Long.MAX_VALUE }
                    .thenBy { it.id }
            )
        }
    }
    val allTasksByGoalId = remember(allTasks) {
        allTasks.groupBy { it.goalId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("月間プラン") },
                navigationIcon = {
                    if (onBack != null) TextButton(onClick = onBack) { Text("戻る") }
                },
                actions = {
                    if (onOpenMilestoneManager != null) {
                        TextButton(onClick = onOpenMilestoneManager) { Text("管理") }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            loadError?.let { error ->
                item {
                    Card(modifier = Modifier.padding(8.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("月間データの読み込みでエラーが発生しました。", color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.padding(vertical = 3.dp))
                            Text(error, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Text(
                    "WBSビュー（マイルストーン > タスク）",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(8.dp)
                )
            }
            item {
                Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = openOnly, onClick = { openOnly = !openOnly }, label = { Text("未完了のみ") })
                    FilterChip(selected = dueThisMonthOnly, onClick = { dueThisMonthOnly = !dueThisMonthOnly }, label = { Text("今月期限のみ") })
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(formatDate(monthStart), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatDate(monthEnd - 1), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (visibleMilestones.isEmpty()) {
                item {
                    Text(
                        "マイルストーンがありません。「管理」から追加してください。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                visibleMilestones.forEach { milestone ->
                    val goalId = milestone.goalId
                    val linkedDisplayTasks = goalId?.let { displayTasksByGoalId[it].orEmpty() } ?: emptyList()
                    val progressSourceTasks = goalId?.let { allTasksByGoalId[it].orEmpty() } ?: emptyList()
                    val progress = calculateMilestoneProgress(progressSourceTasks)
                    val window = calculateMilestoneWindow(milestone, linkedDisplayTasks)
                    val timeline = window?.let { (start, end) ->
                        computeTimelineSpan(start, end, monthStart, monthEnd)
                    }

                    item(key = "milestone-group-${milestone.id}") {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(milestone.title, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "進捗 ${progress.completedCount}/${progress.totalCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(progress = { progress.progress }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            WbsTimelineBar(timeline, barColor = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (linkedDisplayTasks.isEmpty()) {
                        item(key = "milestone-empty-${milestone.id}") {
                            Text(
                                "該当タスクなし",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 20.dp, end = 12.dp, bottom = 8.dp)
                            )
                        }
                    } else {
                        items(linkedDisplayTasks, key = { "task-${milestone.id}-${it.id}" }) { task ->
                            val taskStart = task.start ?: task.dueDate
                            val taskEnd = task.dueDate ?: task.start
                            val taskTimeline = if (taskStart != null && taskEnd != null) {
                                computeTimelineSpan(taskStart, taskEnd, monthStart, monthEnd)
                            } else {
                                null
                            }

                            Column(Modifier.padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 6.dp)) {
                                Text(task.title, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(2.dp))
                                val effectiveDue = task.dueDate ?: milestoneDueByGoalId[task.goalId]
                                val dueLabel = effectiveDue?.let { formatDate(it) } ?: "未設定"
                                Text(
                                    "期限: $dueLabel / 状態: ${taskStatusLabel(task)}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                                Spacer(Modifier.height(4.dp))
                                val taskColor = if (task.isCompleted) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.tertiary
                                }
                                WbsTimelineBar(taskTimeline, barColor = taskColor)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WbsTimelineBar(
    span: TimelineSpan?,
    barColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (span != null) {
            val left = span.startFraction.coerceIn(0f, 1f)
            val widthFraction = (span.endFraction - span.startFraction).coerceIn(0f, 1f)
            val barStart: Dp = maxWidth * left
            val barWidth: Dp = maxWidth * widthFraction

            Box(
                Modifier
                    .padding(start = barStart)
                    .width(barWidth)
                    .height(8.dp)
                    .background(barColor)
            )
        }
    }
}

private fun monthStartMillis(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun formatDate(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return "%04d-%02d-%02d".format(y, m, d)
}

private fun taskStatusLabel(task: TaskEntity): String {
    if (task.isCompleted) return "完了"
    return when (task.status) {
        "inprogress" -> "進行中"
        "forwarded" -> "繰越"
        else -> "未完了"
    }
}
