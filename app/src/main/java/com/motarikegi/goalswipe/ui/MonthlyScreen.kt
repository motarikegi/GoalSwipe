@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.motarikegi.goalswipe.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.R
import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.ui.gantt.GanttRow
import com.motarikegi.goalswipe.ui.gantt.GanttRowType
import com.motarikegi.goalswipe.ui.navigation.TopBarNavigationIcon
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import com.motarikegi.goalswipe.ui.viewmodel.MonthlyUiState
import com.motarikegi.goalswipe.ui.viewmodel.MilestoneWithTasks
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.ui.tooling.preview.Preview
import com.motarikegi.goalswipe.ui.theme.GoalSwipeTheme

@Composable
fun MonthlyScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    topBarActions: @Composable RowScope.() -> Unit = {},
    onOpenMilestoneManager: (() -> Unit)? = null,
) {
    val uiState by viewModel.monthlyUiState.collectAsState()
    val filterOpenOnly by viewModel.filterOpenOnly.collectAsState()
    val filterDueThisMonthOnly by viewModel.filterDueThisMonthOnly.collectAsState()

    MonthlyScreenContent(
        uiState = uiState,
        openOnly = filterOpenOnly,
        onOpenOnlyChange = viewModel::setFilterOpenOnly,
        dueThisMonthOnly = filterDueThisMonthOnly,
        onDueThisMonthOnlyChange = viewModel::setFilterDueThisMonthOnly,
        onBack = onBack,
        onOpenMilestoneManager = onOpenMilestoneManager,
        topBarActions = topBarActions,
        modifier = modifier
    )
}

@Composable
fun MonthlyScreenContent(
    uiState: MonthlyUiState,
    openOnly: Boolean,
    onOpenOnlyChange: (Boolean) -> Unit,
    dueThisMonthOnly: Boolean,
    onDueThisMonthOnlyChange: (Boolean) -> Unit,
    onBack: (() -> Unit)?,
    onOpenMilestoneManager: (() -> Unit)?,
    topBarActions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        topBar = {
            MonthlyTopBar(
                onBack = onBack,
                onOpenMilestoneManager = onOpenMilestoneManager,
                actions = topBarActions
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            uiState.loadError?.let { error ->
                item { ErrorMessage(error) }
            }

            item {
                SectionHeader(stringResource(R.string.monthly_gantt_chart_header))
            }

            item {
                GanttChartSection(
                    rows = uiState.ganttRows,
                    dayCount = uiState.dayCount
                )
            }

            item {
                SectionHeader(stringResource(R.string.monthly_milestone_tasks_header))
            }

            item {
                FilterSection(
                    openOnly = openOnly,
                    onOpenOnlyChange = onOpenOnlyChange,
                    dueThisMonthOnly = dueThisMonthOnly,
                    onDueThisMonthOnlyChange = onDueThisMonthOnlyChange
                )
            }

            if (uiState.milestones.isEmpty() && !uiState.isLoading) {
                item {
                    EmptyStateMessage(stringResource(R.string.monthly_empty_milestones))
                }
            } else {
                uiState.milestones.forEach { milestoneWithTasks ->
                    stickyHeader(key = "milestone-header-${milestoneWithTasks.milestone.id}") {
                        MilestoneHeader(milestoneWithTasks)
                    }

                    if (milestoneWithTasks.tasks.isEmpty()) {
                        item(key = "milestone-empty-${milestoneWithTasks.milestone.id}") {
                            EmptyStateMessage(stringResource(R.string.monthly_empty_tasks), Modifier.padding(start = 20.dp))
                        }
                    } else {
                        items(
                            items = milestoneWithTasks.tasks,
                            key = { "task-${milestoneWithTasks.milestone.id}-${it.id}" }
                        ) { task ->
                            TaskListItem(task, milestoneWithTasks.milestone)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyTopBar(
    onBack: (() -> Unit)?,
    onOpenMilestoneManager: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit
) {
    TopAppBar(
        title = { Text(stringResource(R.string.monthly_screen_title)) },
        navigationIcon = { TopBarNavigationIcon(onBack = onBack) },
        actions = {
            actions()
            onOpenMilestoneManager?.let {
                TextButton(onClick = it) { Text(stringResource(R.string.monthly_manage_button)) }
            }
        }
    )
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun ErrorMessage(error: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.padding(8.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(stringResource(R.string.monthly_error_load), color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(4.dp))
            Text(error, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun EmptyStateMessage(message: String, modifier: Modifier = Modifier) {
    Text(
        text = message,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun FilterSection(
    openOnly: Boolean,
    onOpenOnlyChange: (Boolean) -> Unit,
    dueThisMonthOnly: Boolean,
    onDueThisMonthOnlyChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = openOnly,
            onClick = { onOpenOnlyChange(!openOnly) },
            label = { Text(stringResource(R.string.monthly_filter_open_only)) }
        )
        FilterChip(
            selected = dueThisMonthOnly,
            onClick = { onDueThisMonthOnlyChange(!dueThisMonthOnly) },
            label = { Text(stringResource(R.string.monthly_filter_due_this_month)) }
        )
    }
}

@Composable
private fun GanttChartSection(
    rows: List<GanttRow>,
    dayCount: Int
) {
    if (rows.isEmpty()) {
        EmptyStateMessage(stringResource(R.string.monthly_empty_gantt))
    } else {
        MonthlyGanttChart(
            rows = rows,
            dayCount = dayCount,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

@Composable
private fun MilestoneHeader(group: MilestoneWithTasks) {
    val dueLabel = group.milestone.dueDate?.let { formatDate(it) } ?: stringResource(R.string.common_not_set)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "${group.milestone.title} (${group.tasks.size}件)  期限: $dueLabel",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun TaskListItem(task: TaskEntity, milestone: MonthlyMilestoneEntity) {
    ListItem(
        headlineContent = { Text(task.title) },
        supportingContent = {
            val effectiveDue = task.dueDate ?: milestone.dueDate
            val dueLabel = effectiveDue?.let { formatDate(it) } ?: stringResource(R.string.common_not_set)
            val statusLabel = taskStatusLabel(task)
            Text(
                stringResource(R.string.monthly_task_info_format, dueLabel, statusLabel),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
    HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp))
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
                    Text(stringResource(R.string.monthly_gantt_label_column), style = MaterialTheme.typography.labelMedium)
                }
                Row(modifier = Modifier.width(chartWidth)) {
                    repeat(dayCount) { i ->
                        Box(modifier = Modifier.width(dayWidth), contentAlignment = Alignment.Center) {
                            Text((i + 1).toString(), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            rows.forEach { row ->
                val isMilestone = row.rowType == GanttRowType.MILESTONE
                val barColor = if (isMilestone) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                } else {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width(labelWidth)) {
                        if (isMilestone) {
                            AssistChip(onClick = {}, label = { Text("${row.label} (${row.taskCount})") })
                        } else {
                            Text(
                                " - ${row.label}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                modifier = Modifier.padding(start = 4.dp)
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
                                .height(if (isMilestone) 24.dp else 16.dp)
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

private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

private fun formatDate(millis: Long): String {
    val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    return date.format(dateFormatter)
}

@Composable
private fun taskStatusLabel(task: TaskEntity): String {
    if (task.isCompleted) return stringResource(R.string.monthly_task_status_completed)
    return when (task.status) {
        "inprogress" -> stringResource(R.string.monthly_task_status_inprogress)
        "forwarded" -> stringResource(R.string.monthly_task_status_forwarded)
        else -> stringResource(R.string.monthly_task_status_todo)
    }
}

@Preview(showBackground = true)
@Composable
private fun MonthlyScreenContentPreview() {
    GoalSwipeTheme {
        MonthlyScreenContent(
            uiState = MonthlyUiState(
                milestones = listOf(
                    MilestoneWithTasks(
                        milestone = MonthlyMilestoneEntity(
                            id = 1,
                            monthlyPlanId = 1,
                            goalId = null,
                            roleId = null,
                            startDate = null,
                            title = "マイルストーン1",
                            dueDate = System.currentTimeMillis()
                        ),
                        tasks = listOf(
                            TaskEntity(id = 1, goalId = 1, title = "タスク1", isCompleted = false),
                            TaskEntity(id = 2, goalId = 1, title = "タスク2", isCompleted = true)
                        )
                    )
                ),
                ganttRows = listOf(
                    GanttRow(
                        rowId = "ms-1",
                        milestoneId = 1,
                        taskId = null,
                        label = "マイルストーン1",
                        startDayIndex = 0,
                        daySpan = 10,
                        rowType = GanttRowType.MILESTONE,
                        taskCount = 2
                    )
                ),
                dayCount = 31
            ),
            openOnly = false,
            onOpenOnlyChange = {},
            dueThisMonthOnly = true,
            onDueThisMonthOnlyChange = {},
            onBack = {},
            onOpenMilestoneManager = {},
            topBarActions = {}
        )
    }
}
