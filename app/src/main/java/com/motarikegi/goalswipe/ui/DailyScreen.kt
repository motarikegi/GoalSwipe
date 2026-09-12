@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress(
    "unused",
    "UNUSED_PARAMETER",
    "UNUSED_VARIABLE",
    "UNUSED_VALUE",
    "UnusedAssignment",
    "AssignedValueIsNeverRead",
    "DEPRECATION",
    "RedundantQualifierName",
    "RemoveRedundantQualifierName",
)

package com.motarikegi.goalswipe.ui

import android.app.TimePickerDialog
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import com.motarikegi.goalswipe.domain.PriorityClassifier
import java.time.Instant
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.ui.platform.LocalContext
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.data.pref.UserPrefs
import com.motarikegi.goalswipe.ui.gantt.GanttChartCard
import com.motarikegi.goalswipe.ui.gantt.GanttTaskInput

@Composable
fun DailyScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
    onNavigateRoles: (() -> Unit)? = null,
    onNavigateWeekly: (() -> Unit)? = null,
    onNavigateMonthly: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val weekStart = remember(context) { weekStartMillis(context) }
    val monthStart = remember { dailyMonthStartMillis() }
    var monthlyPlanId by remember { mutableStateOf<Long?>(null) }
    val goals by viewModel.goals.collectAsState(initial = emptyList())
    LaunchedEffect(monthStart) {
        runCatching { viewModel.ensureMonthlyPlan(monthStart) }
            .onSuccess {
                monthlyPlanId = it
            }
            .onFailure { t ->
                Log.e("GoalSwipe", "Daily ensureMonthlyPlan failed", t)
            }
    }
    val milestones: State<List<MonthlyMilestoneEntity>> =
        produceState(initialValue = emptyList(), key1 = monthlyPlanId) {
            if (monthlyPlanId != null) {
                try {
                    viewModel.observeMilestones(monthlyPlanId!!).collect { value = it }
                } catch (t: Throwable) {
                    Log.e("GoalSwipe", "Daily observeMilestones failed", t)
                    value = emptyList()
                }
            }
        }
    val archivedGoals by viewModel.archivedGoals.collectAsState(initial = emptyList())
    val tasks by viewModel.pendingTasks.collectAsState(initial = emptyList())
    val weeklyGoals by viewModel.weeklyGoals(weekStart).collectAsState(initial = emptyList())
    val weeklyGoalById = remember(weeklyGoals) { weeklyGoals.associateBy { it.id } }
    val weeklyGoalTaskLinks by viewModel.weeklyGoalTaskLinks().collectAsState(initial = emptyList())
    val weeklyGoalTitleByTaskId = remember(weeklyGoalTaskLinks, weeklyGoalById) {
        weeklyGoalTaskLinks
            .mapNotNull { link ->
                weeklyGoalById[link.weeklyGoalId]?.title?.let { title -> link.taskId to title }
            }
            .groupBy(keySelector = { it.first }, valueTransform = { it.second })
            .mapValues { (_, titles) -> titles.distinct().joinToString(" / ") }
    }
    val todayTasks = remember(tasks) {
        val tomorrowStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, 1)
        }.timeInMillis
        todayCandidateTasks(tasks = tasks, tomorrowStartMillis = tomorrowStart)
    }
    val todayMilestoneTasks = remember(tasks, milestones.value) {
        val tomorrowStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, 1)
        }.timeInMillis
        val related = milestoneRelatedTasks(tasks, milestoneGoalIds(milestones.value))
        todayCandidateTasks(related, tomorrowStart)
            .sortedBy { it.dueDate ?: Long.MAX_VALUE }
            .take(5)
    }
    val weekEndExclusive = remember(weekStart) { weekStart + 7L * 24L * 60L * 60L * 1000L }
    val weeklyGanttTasks = remember(tasks) {
        tasks.map { task ->
            GanttTaskInput(
                id = task.id,
                title = task.title,
                startAt = task.start ?: task.createdAt,
                endAt = task.dueDate ?: task.end ?: task.start ?: task.createdAt,
            )
        }
    }
    val completedTasks by viewModel.completedTasks.collectAsState(initial = emptyList())
    var showHelp by remember { mutableStateOf(false) }
    var autoOpenedHelp by remember { mutableStateOf(false) }
    var showAddTask by remember { mutableStateOf(false) }
    var showCompletedHistory by remember { mutableStateOf(false) }
    val openTimeSetting = { task: TaskEntity ->
        val defaultStart = task.start ?: (todayStartMillis() + 9 * 60 * 60 * 1000)
        val defaultEnd = task.end ?: (defaultStart + ((task.estimateMin ?: 60) * 60 * 1000))
        showTimePickerDialog(context, defaultStart) { start ->
            val endInitial = if (defaultEnd > start) defaultEnd else start + 60 * 60 * 1000
            showTimePickerDialog(context, endInitial) { pickedEnd ->
                val end = if (pickedEnd > start) pickedEnd else start + 60 * 60 * 1000
                viewModel.blockTask(task.id, start, end)
                val label = formatTimeRange(start, end) ?: "設定済み"
                Toast.makeText(context, "実施時間を設定しました: $label", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        LaunchedEffect(Unit) {
            if (!UserPrefs.isHelpDailyV1Seen(context)) {
                showHelp = true
                autoOpenedHelp = true
            }
        }
        LaunchedEffect(showHelp) {
            if (!showHelp && autoOpenedHelp && !UserPrefs.isHelpDailyV1Seen(context)) {
                UserPrefs.setHelpDailyV1Seen(context)
                autoOpenedHelp = false
            }
        }
        // タイトル行 + ヘルプ
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("今日のタスク", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { showAddTask = true }) { Text("＋タスク") }
            TextButton(onClick = { showCompletedHistory = true }) { Text("履歴") }
            TextButton(onClick = { showHelp = true }) { Text("ヘルプ") }
        }
        HorizontalDivider()
        if (todayMilestoneTasks.isNotEmpty()) {
            Text(
                "今日のマイルストーン関連タスク",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
            )
            todayMilestoneTasks.forEach { t ->
                val goalTitle = goals.firstOrNull { it.id == t.goalId }?.title ?: "未設定ゴール"
                ListItem(
                    headlineContent = { Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        Text(
                            "マイルストーン: $goalTitle / 期限: ${formatDate(t.dueDate) ?: "未設定"}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingContent = { Checkbox(checked = false, onCheckedChange = { viewModel.completeTask(t.id) }) }
                )
                HorizontalDivider()
            }
        }
        GanttChartCard(
            heading = "今週タスク（ガント表示）",
            tasks = weeklyGanttTasks,
            windowStart = weekStart,
            windowEndExclusive = weekEndExclusive,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
        )
        Text("今日のタスク (ABC優先)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(8.dp))
        if (todayTasks.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                    Text("まだタスクがありません")
                    Spacer(Modifier.height(6.dp))
                    Text("・左スワイプ: 完了  右スワイプ: 進行中", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("・A/B/Cをタップで優先度切替", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("・➞ 繰越、✕ 削除、□ 実施時間", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(todayTasks, key = { it.id }) { t ->
                    val goalTitle = goals.firstOrNull { it.id == t.goalId }?.title ?: "未設定ゴール"
                    val linkedWeeklyGoal = weeklyGoalTitleByTaskId[t.id]
                    @Suppress("DEPRECATION")
                    val dismissState = rememberSwipeToDismissBoxState(
                        positionalThreshold = { it * 0.3f },
                        confirmValueChange = { value ->
                            when (value) {
                                SwipeToDismissBoxValue.StartToEnd -> { viewModel.setTaskStatus(t.id, "inprogress"); true }
                                SwipeToDismissBoxValue.EndToStart -> { viewModel.completeTask(t.id); true }
                                else -> false
                            }
                        }
                    )
                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {
                            val dir = dismissState.dismissDirection
                            val text = when (dir) {
                                SwipeToDismissBoxValue.StartToEnd -> "• 進行中"
                                SwipeToDismissBoxValue.EndToStart -> "✓ 完了"
                                else -> ""
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(8.dp), contentAlignment = Alignment.CenterStart) {
                                Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        },
                        content = {
                            ListItem(
                                headlineContent = { Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                supportingContent = {
                                    Column {
                                        Text("ゴール: $goalTitle", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (!linkedWeeklyGoal.isNullOrBlank()) {
                                            Text("今週目標: $linkedWeeklyGoal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (t.timeBlock) {
                                            val block = formatTimeRange(t.start, t.end)
                                            if (block != null) {
                                                Text("実施時間: $block", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            AbcChip(selected = t.abc)
                                            Spacer(Modifier.width(12.dp))
                                            OrderButtons(onUp = { viewModel.bumpTaskOrder(t.id, -1) }, onDown = { viewModel.bumpTaskOrder(t.id, +1) })
                                        }
                                        // Suggestions row (G/✕/Block)
                                        run {
                                            val cls = PriorityClassifier.classify(
                                                urgency = t.urgency,
                                                importance = t.importance,
                                                dueAt = t.dueDate?.let { Instant.ofEpochMilli(it) },
                                                estimateMin = t.estimateMin,
                                                roleWeight = 1.0,
                                            )
                                            Row(modifier = Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                if (cls.deleteSuggested) {
                                                    SuggestionChip(onClick = { viewModel.setTaskStatus(t.id, "deleted") }, label = { Text("✕ 削除") })
                                                    Spacer(Modifier.width(6.dp))
                                                }
                                                if (cls.timeBlockSuggested) {
                                                    SuggestionChip(onClick = { openTimeSetting(t) }, label = { Text("□ 実施時間") })
                                                }
                                            }
                                        }
                                        Row(modifier = Modifier.padding(top = 4.dp)) {
                                            TextButton(onClick = { viewModel.forwardTask(t.id, 1) }) { Text("➞ 繰越") }
                                            TextButton(onClick = { viewModel.setTaskStatus(t.id, "deleted") }) { Text("✕ 削除") }
                                            TextButton(onClick = { openTimeSetting(t) }) { Text("□ 実施時間を設定") }
                                        }
                                    }
                                },
                                trailingContent = { Checkbox(checked = false, onCheckedChange = { viewModel.completeTask(t.id) }) }
                            )
                        }
                    )
                }
            }
        }
    }

    if (showAddTask) {
        AddTaskQuickDialogV2(
            goals = goals.map { it.id to it.title },
            weeklyGoals = emptyList(),
            onDismiss = { showAddTask = false },
            onRequestAddGoal = { onNavigateMonthly?.invoke() },
            onConfirm = { goalId, title, note, xp, dueDate, urgency, importance, estimateMin ->
                if (goalId != null && title.isNotBlank()) {
                    viewModel.addTaskClassified(
                        goalId = goalId,
                        title = title.trim(),
                        note = note.ifBlank { null },
                        priority = 0,
                        dueDate = dueDate,
                        xp = xp,
                        urgency = urgency,
                        importance = importance,
                        estimateMin = estimateMin,
                    )
                }
                showAddTask = false
            }
        )
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text("使い方のヒント") },
            text = {
                Column {
                    Text("・タスク: 左→右で進行中、右→左で完了")
                    Text("・ABC: チップをタップで優先度切替、↑↓で順番調整")
                    Text("・行ボタン: ➞繰越 / ✕削除 / □実施時間")
                    Text("・週の情報は Home に集約しています")
                }
            },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("閉じる") } }
        )
    }

    if (showCompletedHistory) {
        val allGoals = (goals + archivedGoals).associateBy { it.id }
        CompletedTaskHistoryDialog(
            tasks = completedTasks,
            goalTitleById = allGoals.mapValues { it.value.title },
            onRestore = { taskId -> viewModel.markIncomplete(taskId) },
            onDismiss = { showCompletedHistory = false },
        )
    }
}

private fun dailyMonthStartMillis(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

@Composable
private fun WeeklyCompassPanel(
    roles: List<Pair<Long, String>>,
    items: List<Pair<Long, String>>, // roleId to goal
    onAddForRole: (Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("役割", modifier = Modifier.weight(0.3f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("最優先アクション", modifier = Modifier.weight(0.6f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.weight(0.1f))
        }
        roles.forEach { (id, name) ->
            val goal = items.firstOrNull { it.first == id }?.second
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(name, modifier = Modifier.weight(0.3f))
                Text(goal ?: "未設定", modifier = Modifier.weight(0.6f), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = if (goal == null) "追加" else "編集",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(0.1f).clickable { onAddForRole(id) }
                )
            }
        }
    }
}

@Composable
private fun AbcChip(selected: String) {
    AssistChip(onClick = {}, label = { Text(selected) })
}

@Composable
private fun OrderButtons(onUp: () -> Unit, onDown: () -> Unit) {
    Row {
        TextButton(onClick = onUp) { Text("↑") }
        TextButton(onClick = onDown) { Text("↓") }
    }
}

@Composable
private fun AddTaskQuickDialog(
    goals: List<Pair<Long, String>>,
    onDismiss: () -> Unit,
    onRequestAddGoal: () -> Unit,
    onConfirm: (Long?, String, String, Int, Long?) -> Unit,
) {
    var selectedGoalIndex by remember { mutableStateOf(0) }
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var xpText by remember { mutableStateOf("10") }
    var dueMillis by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("タスクを追加") },
        text = {
            if (goals.isEmpty()) {
                Column { Text("先にゴールを追加してください。")
                    TextButton(onClick = onRequestAddGoal) { Text("ゴールを追加") }
                }
            } else {
                Column {
                    Text("ゴールを選択")
                    goals.forEachIndexed { index, (_, name) ->
                        Row(modifier = Modifier.fillMaxWidth().clickable { selectedGoalIndex = index }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selectedGoalIndex == index, onClick = { selectedGoalIndex = index })
                            Text(name, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    TextField(value = title, onValueChange = { title = it }, label = { Text("タスク名") })
                    TextField(value = note, onValueChange = { note = it }, label = { Text("メモ(任意)") })
                    TextField(value = xpText, onValueChange = { xpText = it.filter { c -> c.isDigit() }.ifBlank { "0" } }, label = { Text("XP") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("期限: ${formatDate(dueMillis) ?: "未設定"}")
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = { showDatePicker = true }) { Text("選択") }
                    }
                }
            }
        },
        confirmButton = {
            val enabled = goals.isNotEmpty() && title.isNotBlank()
            TextButton(onClick = {
                val goalId = goals.getOrNull(selectedGoalIndex)?.first
                val xp = xpText.toIntOrNull() ?: 0
                onConfirm(goalId, title, note, xp, dueMillis)
            }, enabled = enabled) { Text("追加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dueMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dueMillis = state.selectedDateMillis
                    showDatePicker = false
                }) { Text("決定") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("閉じる") } }
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun AddGoalQuickDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Long?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var targetMillis by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ゴールを追加") },
        text = {
            Column {
                TextField(value = title, onValueChange = { title = it }, label = { Text("タイトル") })
                TextField(value = desc, onValueChange = { desc = it }, label = { Text("説明(任意)") })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("目標日付: ${formatDate(targetMillis) ?: "未設定"}")
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { showDatePicker = true }) { Text("選択") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title, desc, targetMillis) }, enabled = title.isNotBlank()) { Text("追加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = targetMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    targetMillis = state.selectedDateMillis
                    showDatePicker = false
                }) { Text("決定") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("閉じる") } }
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun AddTaskQuickDialogV2(
    goals: List<Pair<Long, String>>,
    weeklyGoals: List<Triple<Long, String, Long?>>,
    onDismiss: () -> Unit,
    onRequestAddGoal: () -> Unit,
    onConfirm: (Long?, String, String, Int, Long?, Int, Int, Int?) -> Unit,
) {
    var selectedGoalIndex by remember { mutableStateOf(0) }
    var selectedWeeklyGoalIndex by remember { mutableStateOf(-1) }
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var xpText by remember { mutableStateOf("10") }
    var dueMillis by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var urgency by remember { mutableStateOf(1) } // 0..2
    var importance by remember { mutableStateOf(1) } // 0..2
    var estimateText by remember { mutableStateOf("") }

    val abcPreview by remember(urgency, importance, dueMillis, estimateText) {
        mutableStateOf(
            run {
                val est = estimateText.toIntOrNull()
                val imminent = dueMillis?.let { due ->
                    val remainingMin = ((due - System.currentTimeMillis()) / 60000L)
                    val threshold = kotlin.math.max(24 * 60L, ((est ?: 0) * 12L) / 10L)
                    remainingMin <= threshold
                } ?: false
                when {
                    imminent || (urgency >= 1 && importance >= 1) -> "A"
                    urgency < 1 && importance >= 1 -> "B"
                    else -> "C"
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("タスクを追加") },
        text = {
            if (goals.isEmpty()) {
                Column {
                    Text("先に月間マイルストーンを追加してください")
                    TextButton(onClick = onRequestAddGoal) { Text("マイルストーンを追加") }
                }
            } else {
                Column {
                    if (weeklyGoals.isNotEmpty()) {
                        Text("今週目標から反映（任意）")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = selectedWeeklyGoalIndex == -1,
                                onClick = { selectedWeeklyGoalIndex = -1 },
                                label = { Text("なし") },
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            weeklyGoals.take(5).forEachIndexed { idx, triple ->
                                FilterChip(
                                    selected = selectedWeeklyGoalIndex == idx,
                                    onClick = {
                                        selectedWeeklyGoalIndex = idx
                                        val weeklyTitle = triple.second
                                        val linkedGoalId = triple.third
                                        if (title.isBlank()) title = weeklyTitle
                                        if (note.isBlank()) note = "今週目標: $weeklyTitle"
                                        val mapped = linkedGoalId?.let { gid -> goals.indexOfFirst { it.first == gid } } ?: -1
                                        if (mapped >= 0) selectedGoalIndex = mapped
                                    },
                                    label = { Text(triple.second) },
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Text("月間マイルストーンを選択")
                    goals.forEachIndexed { index, pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedGoalIndex = index }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedGoalIndex == index, onClick = { selectedGoalIndex = index })
                            Text(pair.second, modifier = Modifier.padding(start = 8.dp))
                        }
                    }

                    TextField(value = title, onValueChange = { title = it }, label = { Text("タスク名") })
                    TextField(value = note, onValueChange = { note = it }, label = { Text("メモ(任意)") })
                    TextField(value = xpText, onValueChange = { xpText = it.filter { ch -> ch.isDigit() }.ifBlank { "0" } }, label = { Text("XP") })

                    Spacer(Modifier.height(8.dp))
                    Text("緊急度")
                    SegmentedButtons3(value = urgency, onValueChange = { urgency = it }, labels = listOf("低", "中", "高"))
                    Spacer(Modifier.height(6.dp))
                    Text("重要度")
                    SegmentedButtons3(value = importance, onValueChange = { importance = it }, labels = listOf("低", "中", "高"))
                    Spacer(Modifier.height(6.dp))
                    TextField(value = estimateText, onValueChange = { estimateText = it.filter { ch -> ch.isDigit() } }, label = { Text("所要(分)") })

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("期限: ${formatDate(dueMillis) ?: "未設定"}")
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = { showDatePicker = true }) { Text("選択") }
                    }
                    Spacer(Modifier.height(6.dp))
                    AssistChip(onClick = {}, label = { Text("ABC: $abcPreview") })
                }
            }
        },
        confirmButton = {
            val enabled = goals.isNotEmpty() && title.isNotBlank()
            TextButton(onClick = {
                val goalId = goals.getOrNull(selectedGoalIndex)?.first
                val xp = xpText.toIntOrNull() ?: 0
                val est = estimateText.toIntOrNull()
                onConfirm(goalId, title, note, xp, dueMillis, urgency, importance, est)
            }, enabled = enabled) { Text("追加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dueMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dueMillis = state.selectedDateMillis
                    showDatePicker = false
                }) { Text("決定") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("閉じる") } }
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun SegmentedButtons3(
    value: Int,
    onValueChange: (Int) -> Unit,
    labels: List<String>,
) {
    Row {
        labels.forEachIndexed { idx, label ->
            val selected = value == idx
            FilterChip(
                selected = selected,
                onClick = { onValueChange(idx) },
                label = { Text(label) },
                modifier = Modifier.padding(end = 6.dp)
            )
        }
    }
}

@Composable
private fun CompletedTaskHistoryDialog(
    tasks: List<com.motarikegi.goalswipe.data.entity.TaskEntity>,
    goalTitleById: Map<Long, String>,
    onRestore: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val sorted = tasks.sortedByDescending { it.completedAt ?: 0L }.take(100)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("完了タスク履歴（最新100件）") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (sorted.isEmpty()) {
                    Text("完了タスクはまだありません。", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    sorted.forEach { task ->
                        val goalTitle = goalTitleById[task.goalId] ?: "（アーカイブ済みマイルストーン）"
                        val completed = formatDate(task.completedAt) ?: "-"
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("月間マイルストーン: $goalTitle", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("完了日: $completed", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { onRestore(task.id) }) { Text("再開") }
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("閉じる") } },
    )
}

@Composable
private fun GoalArchiveManagerDialog(
    activeGoals: List<com.motarikegi.goalswipe.data.entity.GoalEntity>,
    archivedGoals: List<com.motarikegi.goalswipe.data.entity.GoalEntity>,
    onArchive: (Long) -> Unit,
    onRestore: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("月間マイルストーン管理") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("進行中マイルストーン", style = MaterialTheme.typography.labelLarge)
                if (activeGoals.isEmpty()) {
                    Text("なし", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    activeGoals.forEach { g ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(g.title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TextButton(onClick = { onArchive(g.id) }) { Text("アーカイブ") }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text("アーカイブ済みマイルストーン", style = MaterialTheme.typography.labelLarge)
                if (archivedGoals.isEmpty()) {
                    Text("なし", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    archivedGoals.forEach { g ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(g.title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TextButton(onClick = { onRestore(g.id) }) { Text("復元") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("閉じる") } },
    )
}

@Composable
private fun WeeklyCompassPanelCompact(
    roles: List<Pair<Long, String>>,
    items: List<Pair<Long, String>>, // roleId to goal
    onAddForRole: (Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("役割", modifier = Modifier.weight(0.3f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("最優先アクション", modifier = Modifier.weight(0.6f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.weight(0.1f))
        }
        val display = roles.take(2)
        val remain = (roles.size - display.size).coerceAtLeast(0)
        display.forEach { (id, name) ->
            val goal = items.firstOrNull { it.first == id }?.second
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(name, modifier = Modifier.weight(0.3f))
                Text(goal ?: "未設定", modifier = Modifier.weight(0.6f), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = if (goal == null) "追加" else "編集",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(0.1f).clickable { onAddForRole(id) }
                )
            }
        }
        if (remain > 0) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                AssistChip(onClick = {}, label = { Text("他 ${remain} 件…") })
            }
        }
    }
}

private fun weekStartMillis(context: android.content.Context): Long {
    val cal = Calendar.getInstance()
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

private fun todayStartMillis(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun formatDate(millis: Long?): String? {
    if (millis == null) return null
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        sdf.format(java.util.Date(millis))
    } catch (_: Throwable) { null }
}

private fun formatTimeRange(start: Long?, end: Long?): String? {
    if (start == null || end == null || end <= start) return null
    return try {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        "${sdf.format(java.util.Date(start))}-${sdf.format(java.util.Date(end))}"
    } catch (_: Throwable) { null }
}

private fun showTimePickerDialog(
    context: android.content.Context,
    initialMillis: Long,
    onSelected: (Long) -> Unit,
) {
    val cal = Calendar.getInstance().apply { timeInMillis = initialMillis }
    TimePickerDialog(
        context,
        { _, hourOfDay, minute ->
            val selected = Calendar.getInstance().apply {
                timeInMillis = initialMillis
                set(Calendar.HOUR_OF_DAY, hourOfDay)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            onSelected(selected)
        },
        cal.get(Calendar.HOUR_OF_DAY),
        cal.get(Calendar.MINUTE),
        true
    ).show()
}
