@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.ui.gantt.GanttRow
import com.motarikegi.goalswipe.ui.gantt.GanttRowType
import com.motarikegi.goalswipe.ui.gantt.buildMonthlyGanttBars
import com.motarikegi.goalswipe.ui.navigation.TopBarNavigationIcon
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import java.util.Calendar

@Composable
fun MonthlyScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    topBarActions: @Composable RowScope.() -> Unit = {},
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

    var openOnly by remember { mutableStateOf(true) }
    var dueThisMonthOnly by remember { mutableStateOf(false) }

    val sourceTasks = remember(
        pendingTasks.value,
        completedTasks.value,
        openOnly,
    ) {
        if (openOnly) {
            pendingTasks.value
        } else {
            (pendingTasks.value + completedTasks.value).distinctBy { it.id }
        }
    }

    val linkedTasksByMilestoneId = remember(
        sourceTasks,
        visibleMilestones,
        dueThisMonthOnly,
        monthStart,
        monthEnd,
    ) {
        visibleMilestones.associate { milestone ->
            val fallbackDueDate = milestone.dueDate
            val linkedTasks = sourceTasks
                .filter { task ->
                    isTaskLinkedToMilestone(task, milestone) &&
                        (!dueThisMonthOnly || overlapsMonth(task, fallbackDueDate, monthStart, monthEnd))
                }
                .sortedWith(
                    compareBy<TaskEntity> { taskSortAnchor(it, fallbackDueDate) == null }
                        .thenBy { taskSortAnchor(it, fallbackDueDate) ?: Long.MAX_VALUE }
                        .thenBy { it.id }
                )
            milestone.id to linkedTasks
        }
    }

    val ganttRows = remember(visibleMilestones, linkedTasksByMilestoneId, monthStart, monthEnd) {
        buildMonthlyGanttBars(
            milestones = visibleMilestones,
            tasksByMilestoneId = linkedTasksByMilestoneId,
            monthStart = monthStart,
            monthEndExclusive = monthEnd,
        )
    }
    val dayCount = remember(monthStart, monthEnd) {
        ((monthEnd - monthStart) / DAY_MILLIS).toInt().coerceAtLeast(1)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("月間プラン") },
                navigationIcon = { TopBarNavigationIcon(onBack = onBack) },
                actions = {
                    topBarActions()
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
                    "ガントチャート",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp)
                )
            }
            item {
                if (ganttRows.isEmpty()) {
                    Text(
                        "表示できる期間データがありません。開始日/期限を設定してください。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                } else {
                    MonthlyGanttChart(
                        rows = ganttRows,
                        dayCount = dayCount,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }

            item {
                Text(
                    "マイルストーン別タスク",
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
                    val linkedTasks = linkedTasksByMilestoneId[milestone.id].orEmpty()
                    item(key = "milestone-group-${milestone.id}") {
                        val dueLabel = milestone.dueDate?.let { formatDate(it) } ?: "未設定"
                        Text(
                            "${milestone.title} (${linkedTasks.size}件)  期限: $dueLabel",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    if (linkedTasks.isEmpty()) {
                        item(key = "milestone-empty-${milestone.id}") {
                            Text(
                                "該当タスクなし",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 20.dp, end = 12.dp, bottom = 8.dp)
                            )
                        }
                    } else {
                        items(linkedTasks, key = { "task-${milestone.id}-${it.id}" }) { task ->
                            androidx.compose.material3.ListItem(
                                headlineContent = { Text(task.title) },
                                supportingContent = {
                                    val effectiveDue = task.dueDate ?: milestone.dueDate
                                    val dueLabel = effectiveDue?.let { formatDate(it) } ?: "未設定"
                                    Text(
                                        "期限: $dueLabel / 状態: ${taskStatusLabel(task)}",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyGanttChart(
    rows: List<GanttRow>,
    dayCount: Int,
    modifier: Modifier = Modifier,
) {
    val dayWidth = 20.dp
    val labelWidth = 130.dp
    val chartWidth = dayWidth * dayCount
    val scrollState = rememberScrollState()

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .padding(8.dp)
                .horizontalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.width(labelWidth)) {
                    Text("件名", style = MaterialTheme.typography.labelMedium)
                }
                Row(modifier = Modifier.width(chartWidth)) {
                    for (day in 1..dayCount) {
                        Box(modifier = Modifier.width(dayWidth), contentAlignment = Alignment.Center) {
                            Text(day.toString(), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            rows.forEach { row ->
                val isMilestone = row.rowType == GanttRowType.MILESTONE
                val barColor = if (isMilestone) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                } else {
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                }
                val barHeight = if (isMilestone) 24.dp else 16.dp

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width(labelWidth)) {
                        if (isMilestone) {
                            AssistChip(onClick = {}, label = { Text("${row.label} (${row.taskCount})") })
                        } else {
                            Text(
                                "  - ${row.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(chartWidth)
                            .height(32.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(start = dayWidth * row.startDayIndex)
                                .width(dayWidth * row.daySpan)
                                .height(barHeight)
                                .clip(RoundedCornerShape(6.dp))
                                .align(Alignment.CenterStart)
                                .background(barColor)
                        )
                    }
                }
            }
        }
    }
}

private val DAY_MILLIS: Long = 24L * 60L * 60L * 1000L

private operator fun Dp.times(value: Int): Dp = this * value.toFloat()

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

private fun isTaskLinkedToMilestone(task: TaskEntity, milestone: MonthlyMilestoneEntity): Boolean {
    val byGoal = milestone.goalId?.let { milestoneGoalId ->
        task.goalId == milestoneGoalId || task.linkedGoalId == milestoneGoalId
    } ?: false
    val byRole = milestone.roleId?.let { milestoneRoleId ->
        task.roleId == milestoneRoleId
    } ?: false
    return byGoal || byRole
}

private fun taskTimelineBounds(task: TaskEntity, fallbackDueDate: Long?): Pair<Long, Long>? {
    val points = listOfNotNull(task.start, task.dueDate, task.end)
    if (points.isNotEmpty()) {
        return points.minOrNull()!! to points.maxOrNull()!!
    }
    return fallbackDueDate?.let { it to it }
}

private fun taskSortAnchor(task: TaskEntity, fallbackDueDate: Long?): Long? =
    taskTimelineBounds(task, fallbackDueDate)?.first

private fun overlapsMonth(
    task: TaskEntity,
    fallbackDueDate: Long?,
    monthStart: Long,
    monthEndExclusive: Long,
): Boolean {
    val bounds = taskTimelineBounds(task, fallbackDueDate) ?: return false
    return bounds.second >= monthStart && bounds.first < monthEndExclusive
}

