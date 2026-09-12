@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import android.content.Context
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.data.pref.UserPrefs
import com.motarikegi.goalswipe.ui.gantt.GanttRow
import com.motarikegi.goalswipe.ui.gantt.GanttRowType
import com.motarikegi.goalswipe.ui.gantt.buildMonthlyGanttBars
import com.motarikegi.goalswipe.ui.navigation.TopBarNavigationIcon
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import java.util.Calendar

private enum class GanttRangeMode {
    DAY,
    WEEK,
    MONTH,
}

@Composable
fun MonthlyGanttScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    topBarActions: @Composable RowScope.() -> Unit = {},
) {
    val context = LocalContext.current
    var anchorDayStart by remember { mutableStateOf(todayStartMillisForGantt()) }
    val monthStart = remember(anchorDayStart) { monthStartMillisForGantt(anchorDayStart) }
    val weekStart = remember(anchorDayStart, context) { weekStartMillisForGantt(anchorDayStart, context) }
    var planId by remember { mutableStateOf<Long?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(monthStart) {
        runCatching { viewModel.ensureMonthlyPlan(monthStart) }
            .onSuccess {
                planId = it
                loadError = null
            }
            .onFailure { t ->
                Log.e("GoalSwipe", "MonthlyGanttScreen ensureMonthlyPlan failed", t)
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
                    Log.e("GoalSwipe", "MonthlyGanttScreen observeMilestones failed", t)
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
    val dayEnd = remember(anchorDayStart) { anchorDayStart + DAY_MILLIS }
    val weekEnd = remember(weekStart) { weekStart + 7L * DAY_MILLIS }

    var rangeMode by remember { mutableStateOf(GanttRangeMode.DAY) }
    val rangeStart = remember(rangeMode, anchorDayStart, weekStart, monthStart) {
        when (rangeMode) {
            GanttRangeMode.DAY -> anchorDayStart
            GanttRangeMode.WEEK -> weekStart
            GanttRangeMode.MONTH -> monthStart
        }
    }
    val rangeEndExclusive = remember(rangeMode, dayEnd, weekEnd, monthEnd) {
        when (rangeMode) {
            GanttRangeMode.DAY -> dayEnd
            GanttRangeMode.WEEK -> weekEnd
            GanttRangeMode.MONTH -> monthEnd
        }
    }
    val rangeText = remember(rangeStart, rangeEndExclusive, rangeMode) {
        when (rangeMode) {
            GanttRangeMode.DAY -> formatDateForGantt(rangeStart)
            else -> "${formatDateForGantt(rangeStart)} - ${formatDateForGantt(rangeEndExclusive - 1)}"
        }
    }

    var openOnly by remember { mutableStateOf(true) }
    var dueInRangeOnly by remember { mutableStateOf(false) }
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
        dueInRangeOnly,
        rangeStart,
        rangeEndExclusive,
    ) {
        visibleMilestones.associate { milestone ->
            val fallbackDueDate = milestone.dueDate
            val linkedTasks = sourceTasks
                .filter { task ->
                    isTaskLinkedToMilestoneForGantt(task, milestone) &&
                        (!dueInRangeOnly || overlapsRangeForGantt(task, fallbackDueDate, rangeStart, rangeEndExclusive))
                }
                .sortedWith(compareBy<TaskEntity> { it.start ?: it.dueDate ?: it.end ?: Long.MAX_VALUE }.thenBy { it.id })
            milestone.id to linkedTasks
        }
    }

    val ganttRows = remember(visibleMilestones, linkedTasksByMilestoneId, rangeStart, rangeEndExclusive) {
        buildMonthlyGanttBars(
            milestones = visibleMilestones,
            tasksByMilestoneId = linkedTasksByMilestoneId,
            monthStart = rangeStart,
            monthEndExclusive = rangeEndExclusive,
        )
    }
    val dayCount = remember(rangeStart, rangeEndExclusive) {
        ((rangeEndExclusive - rangeStart) / DAY_MILLIS).toInt().coerceAtLeast(1)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ガント", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { TopBarNavigationIcon(onBack = onBack) },
                actions = {
                    topBarActions()
                }
            )
        }
    ) { padding ->
        LazyColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            loadError?.let { error ->
                item {
                    Card(modifier = Modifier.padding(8.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("ガントデータの読み込みでエラーが発生しました。", color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.padding(vertical = 3.dp))
                            Text(error, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { anchorDayStart = shiftAnchorForMode(anchorDayStart, rangeMode, -1) }) { Text("＜") }
                        Text(rangeText, style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { anchorDayStart = shiftAnchorForMode(anchorDayStart, rangeMode, +1) }) { Text("＞") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = rangeMode == GanttRangeMode.DAY,
                            onClick = { rangeMode = GanttRangeMode.DAY },
                            label = { Text("日") }
                        )
                        FilterChip(
                            selected = rangeMode == GanttRangeMode.WEEK,
                            onClick = { rangeMode = GanttRangeMode.WEEK },
                            label = { Text("週") }
                        )
                        FilterChip(
                            selected = rangeMode == GanttRangeMode.MONTH,
                            onClick = { rangeMode = GanttRangeMode.MONTH },
                            label = { Text("月") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = openOnly, onClick = { openOnly = !openOnly }, label = { Text("未完了のみ") })
                        FilterChip(
                            selected = dueInRangeOnly,
                            onClick = { dueInRangeOnly = !dueInRangeOnly },
                            label = { Text("表示レンジ内のみ") }
                        )
                    }
                }
            }

            item {
                if (ganttRows.isEmpty()) {
                    Text(
                        "表示できる期間データがありません。開始日/期限を設定してください。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                } else {
                    MonthlyGanttChartPanel(
                        rows = ganttRows,
                        dayCount = dayCount,
                        rangeLabel = when (rangeMode) {
                            GanttRangeMode.DAY -> "日次"
                            GanttRangeMode.WEEK -> "週次"
                            GanttRangeMode.MONTH -> "月次"
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyGanttChartPanel(
    rows: List<GanttRow>,
    dayCount: Int,
    rangeLabel: String,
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
            Text(
                "$rangeLabel の表示",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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

private fun todayStartMillisForGantt(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun monthStartMillisForGantt(baseMillis: Long): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = baseMillis }
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun weekStartMillisForGantt(baseMillis: Long, context: Context): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = baseMillis }
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val dow = cal.get(Calendar.DAY_OF_WEEK)
    val sundayStart = UserPrefs.isWeekStartSunday(context)
    val offset = if (sundayStart) {
        (dow - Calendar.SUNDAY + 7) % 7
    } else {
        if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
    }
    cal.add(Calendar.DAY_OF_MONTH, -offset)
    return cal.timeInMillis
}

private fun shiftAnchorForMode(anchorDayStart: Long, mode: GanttRangeMode, delta: Int): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = anchorDayStart }
    when (mode) {
        GanttRangeMode.DAY -> cal.add(Calendar.DAY_OF_MONTH, delta)
        GanttRangeMode.WEEK -> cal.add(Calendar.DAY_OF_MONTH, delta * 7)
        GanttRangeMode.MONTH -> cal.add(Calendar.MONTH, delta)
    }
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun formatDateForGantt(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return "%04d-%02d-%02d".format(y, m, d)
}

private fun isTaskLinkedToMilestoneForGantt(task: TaskEntity, milestone: MonthlyMilestoneEntity): Boolean {
    val byGoal = milestone.goalId?.let { milestoneGoalId ->
        task.goalId == milestoneGoalId || task.linkedGoalId == milestoneGoalId
    } ?: false
    val byRole = milestone.roleId?.let { milestoneRoleId ->
        task.roleId == milestoneRoleId
    } ?: false
    return byGoal || byRole
}

private fun taskTimelineBoundsForGantt(task: TaskEntity, fallbackDueDate: Long?): Pair<Long, Long>? {
    val points = listOfNotNull(task.start, task.dueDate, task.end)
    if (points.isNotEmpty()) {
        return points.minOrNull()!! to points.maxOrNull()!!
    }
    return fallbackDueDate?.let { it to it }
}

private fun overlapsRangeForGantt(
    task: TaskEntity,
    fallbackDueDate: Long?,
    rangeStart: Long,
    rangeEndExclusive: Long,
): Boolean {
    val bounds = taskTimelineBoundsForGantt(task, fallbackDueDate) ?: return false
    return bounds.second >= rangeStart && bounds.first < rangeEndExclusive
}
