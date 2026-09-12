@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class
)

package com.motarikegi.goalswipe.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.R
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.ui.gantt.GanttChartCard
import com.motarikegi.goalswipe.ui.gantt.GanttTaskInput
import com.motarikegi.goalswipe.ui.viewmodel.MonthlyUiState
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import java.util.Calendar

@Composable
fun MonthlyScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onOpenMilestoneManager: (() -> Unit)? = null,
    onOpenMilestoneDetail: ((Long) -> Unit)? = null,
) {
    val monthStart = remember { monthStartMillis() }

    LaunchedEffect(monthStart) {
        viewModel.monthlyMonthStart.value = monthStart
    }

    val uiState by viewModel.monthlyUiState.collectAsState(initial = MonthlyUiState())
    val openOnly by viewModel.monthlyOpenOnly.collectAsState()
    val dueThisMonthOnly by viewModel.monthlyDueThisMonthOnly.collectAsState()

    MonthlyScreenContent(
        uiState = uiState,
        openOnly = openOnly,
        dueThisMonthOnly = dueThisMonthOnly,
        onToggleOpenOnly = { viewModel.monthlyOpenOnly.value = !openOnly },
        onToggleDueThisMonthOnly = { viewModel.monthlyDueThisMonthOnly.value = !dueThisMonthOnly },
        monthStart = monthStart,
        modifier = modifier,
        onBack = onBack,
        onOpenMilestoneManager = onOpenMilestoneManager,
        onOpenMilestoneDetail = onOpenMilestoneDetail,
    )
}

@Composable
fun MonthlyScreenContent(
    uiState: MonthlyUiState,
    openOnly: Boolean,
    dueThisMonthOnly: Boolean,
    onToggleOpenOnly: () -> Unit,
    onToggleDueThisMonthOnly: () -> Unit,
    monthStart: Long,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onOpenMilestoneManager: (() -> Unit)? = null,
    onOpenMilestoneDetail: ((Long) -> Unit)? = null,
) {
    val monthEndExclusive = remember(monthStart) {
        Calendar.getInstance().apply {
            timeInMillis = monthStart
            add(Calendar.MONTH, 1)
        }.timeInMillis
    }

    val ganttTasks = remember(uiState.milestones) {
        uiState.milestones.flatMap { milestoneWithTasks ->
            val milestone = milestoneWithTasks.milestone
            val milestoneInput = GanttTaskInput(
                id = milestone.id,
                title = "[M] ${milestone.title}",
                startAt = milestone.startDate,
                endAt = milestone.dueDate
            )
            val taskInputs = milestoneWithTasks.tasks.map { task ->
                GanttTaskInput(
                    id = task.id + 1000000L,
                    title = task.title,
                    startAt = task.start ?: task.dueDate,
                    endAt = task.dueDate
                )
            }
            listOf(milestoneInput) + taskInputs
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.monthly_title)) },
                navigationIcon = {
                    if (onBack != null) TextButton(onClick = onBack) { Text(stringResource(R.string.common_back)) }
                },
                actions = {
                    if (onOpenMilestoneManager != null) {
                        TextButton(onClick = onOpenMilestoneManager) { Text(stringResource(R.string.action_edit)) }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            uiState.loadError?.let { error ->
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

            if (ganttTasks.isNotEmpty()) {
                item(key = "gantt-chart-card") {
                    GanttChartCard(
                        heading = stringResource(R.string.monthly_gantt_heading),
                        tasks = ganttTasks,
                        windowStart = monthStart,
                        windowEndExclusive = monthEndExclusive,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            item {
                Text(
                    stringResource(R.string.monthly_milestone_tasks),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(8.dp)
                )
            }

            item {
                Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = openOnly,
                        onClick = onToggleOpenOnly,
                        label = { Text(stringResource(R.string.monthly_filter_open)) }
                    )
                    FilterChip(
                        selected = dueThisMonthOnly,
                        onClick = onToggleDueThisMonthOnly,
                        label = { Text(stringResource(R.string.monthly_filter_due_month)) }
                    )
                }
            }

            if (uiState.milestones.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.monthly_no_milestones),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                uiState.milestones.forEach { milestoneWithTasks ->
                    val milestone = milestoneWithTasks.milestone
                    val linkedTasks = milestoneWithTasks.tasks

                    stickyHeader(key = "milestone-group-${milestone.id}") {
                        val dueLabel = milestone.dueDate?.let { formatDate(it) } ?: stringResource(R.string.common_not_set)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "${milestone.title} (${linkedTasks.size}件)  期限: $dueLabel",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                )
                                if (onOpenMilestoneDetail != null) {
                                    TextButton(onClick = { onOpenMilestoneDetail(milestone.id) }) {
                                        Text("詳細")
                                    }
                                }
                            }
                        }
                    }

                    if (linkedTasks.isEmpty()) {
                        item(key = "milestone-empty-${milestone.id}") {
                            Text(
                                stringResource(R.string.monthly_no_tasks),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 20.dp, end = 12.dp, bottom = 8.dp)
                            )
                        }
                    } else {
                        items(linkedTasks, key = { "task-${milestone.id}-${it.id}" }) { task ->
                            ListItem(
                                headlineContent = { Text(task.title) },
                                supportingContent = {
                                    val dueLabel = task.dueDate?.let { formatDate(it) } ?: stringResource(R.string.common_not_set)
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
