@file:OptIn(ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import com.motarikegi.goalswipe.domain.PriorityClassifier
import java.time.Instant
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.ui.platform.LocalContext
import com.motarikegi.goalswipe.data.pref.UserPrefs

@Composable
fun DailyScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
    onNavigateRoles: (() -> Unit)? = null,
    onNavigateWeekly: (() -> Unit)? = null,
) {
    val roles by viewModel.roles.collectAsState(initial = emptyList())
    val goals by viewModel.goals.collectAsState(initial = emptyList())
    val tasks by viewModel.pendingTasks.collectAsState(initial = emptyList())
    val weekStart = remember { weekStartMillis() }
    val compass by viewModel.compass(weekStart).collectAsState(initial = emptyList())

    val context = LocalContext.current
    var showHelp by remember { mutableStateOf(false) }
    var autoOpenedHelp by remember { mutableStateOf(false) }
    var editingRoleId by remember { mutableStateOf<Long?>(null) }
    var compassText by remember { mutableStateOf("") }
    var showAddTask by remember { mutableStateOf(false) }
    var showAddGoal by remember { mutableStateOf(false) }
    var lastDelegateName by rememberSaveable { mutableStateOf("") }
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
            Text("今日のページ", style = MaterialTheme.typography.titleLarge, color = Color.Black)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { showAddTask = true }) { Text("＋タスク") }
            TextButton(onClick = { showAddGoal = true }) { Text("＋ゴール") }
            TextButton(onClick = { showHelp = true }) { Text("ヘルプ") }
        }

        // 週データのピン留め（今週の指針 / ロール最優先）
        val weekStartPinned = remember { weekStartMillis() }
        val weeklyGoalsPinned = viewModel.weeklyGoals(weekStartPinned).collectAsState(initial = emptyList())
        val compassPinned = viewModel.compass(weekStartPinned).collectAsState(initial = emptyList())
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            Column(modifier = Modifier.padding(8.dp)) {
                Text("今週の指針", style = MaterialTheme.typography.labelLarge, color = Color.Black)
                val wg = weeklyGoalsPinned.value
                if (wg.isEmpty()) {
                    Text("未設定", color = Color.DarkGray)
                } else {
                    wg.take(3).forEach { g -> Text("・${g.title}", color = Color.DarkGray) }
                }
                Spacer(Modifier.height(6.dp))
                Text("ロール最優先", style = MaterialTheme.typography.labelLarge, color = Color.Black)
                val comp = compassPinned.value
                if (comp.isEmpty()) {
                    Text("未設定（週画面の『指針から配分』で提案）", color = Color.DarkGray)
                } else {
                    comp.take(3).forEach { c -> Text("・${c.goal}", color = Color.DarkGray) }
                }
                Spacer(Modifier.height(6.dp))
                val q2ratio by viewModel.weeklyQ2Ratio(weekStartPinned).collectAsState(initial = 0f)
                Text("第Ⅱ比率: ${(q2ratio * 100).toInt()}%", color = Color.DarkGray)
            }
        }

        // Compact Weekly Compass (collapsible)
        var collapsed by rememberSaveable { mutableStateOf(false) }
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            Column(modifier = Modifier.padding(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("週間コンパス", style = MaterialTheme.typography.titleSmall, color = Color.Black)
                    Spacer(Modifier.width(8.dp))
                    val rolesCount = roles.size
                    val itemsCount = compass.size
                    AssistChip(onClick = {}, label = { Text("役割 ${rolesCount}・指針 ${itemsCount}") })
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        collapsed = !collapsed
                        UserPrefs.setDailyCompassCollapsed(context, collapsed)
                    }) { Text(if (collapsed) "展開" else "折りたたむ") }
                    TextButton(onClick = { onNavigateWeekly?.invoke() }) { Text("週画面へ") }
                }
                if (!collapsed) {
                    Spacer(Modifier.height(6.dp))
                    WeeklyCompassPanelCompact(
                        roles = roles.map { it.id to it.name },
                        items = compass.map { it.roleId to it.goal },
                        onAddForRole = { roleId ->
                            editingRoleId = roleId
                            compassText = compass.firstOrNull { it.roleId == roleId }?.goal ?: ""
                        }
                    )
                }
            }
        }
        Divider()
        Text("今日のタスク (ABC優先)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(8.dp), color = Color.Black)
        if (tasks.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                    Text("まだタスクがありません", color = Color.Black)
                    Spacer(Modifier.height(6.dp))
                    Text("・左スワイプ: 完了  右スワイプ: 進行中", color = Color.DarkGray)
                    Text("・A/B/Cをタップで優先度切替", color = Color.DarkGray)
                    Text("・➞ 繰越、✕ 削除、@ 委任、□ ブロック", color = Color.DarkGray)
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(tasks, key = { it.id }) { t ->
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
                                Text(text, color = Color.DarkGray)
                            }
                        },
                        content = {
                            ListItem(
                                headlineContent = { Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.Black) },
                                supportingContent = {
                                    Column {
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
                                                if (cls.delegateSuggested) {
                                                    SuggestionChip(onClick = {
                                                        if (lastDelegateName.isNotBlank()) {
                                                            viewModel.delegateTask(t.id, lastDelegateName)
                                                        } else {
                                                            // open dialog via button fallback
                                                            // no-op here; users can tap @委任 ボタン
                                                        }
                                                    }, label = { Text("G 委任") })
                                                    Spacer(Modifier.width(6.dp))
                                                }
                                                if (cls.deleteSuggested) {
                                                    SuggestionChip(onClick = { viewModel.setTaskStatus(t.id, "deleted") }, label = { Text("✕ 削除") })
                                                    Spacer(Modifier.width(6.dp))
                                                }
                                                if (cls.timeBlockSuggested) {
                                                    SuggestionChip(onClick = {
                                                        val start = todayStartMillis() + 9 * 60 * 60 * 1000
                                                        val end = start + ((t.estimateMin ?: 60) * 60 * 1000)
                                                        viewModel.blockTask(t.id, start, end)
                                                    }, label = { Text("□ ブロック") })
                                                }
                                            }
                                        }
                                        Row(modifier = Modifier.padding(top = 4.dp)) {
                                            TextButton(onClick = { viewModel.forwardTask(t.id, 1) }) { Text("➞ 繰越") }
                                            TextButton(onClick = { viewModel.setTaskStatus(t.id, "deleted") }) { Text("✕ 削除") }
                                            DelegateButton { name -> lastDelegateName = name; viewModel.delegateTask(t.id, name) }
                                            TextButton(onClick = {
                                                val start = todayStartMillis() + 9 * 60 * 60 * 1000 // 09:00
                                                val end = start + 60 * 60 * 1000 // +1h
                                                viewModel.blockTask(t.id, start, end)
                                            }) { Text("□ 時間ブロック") }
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
        // 簡易ノート欄（保存はViewModel経由）
        var note by remember { mutableStateOf("") }
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextField(value = note, onValueChange = {
                note = it
                viewModel.saveJournal(todayStartMillis(), it)
            }, modifier = Modifier.weight(1f), label = { Text("今日のノート") })
        }
    }

    if (showAddTask) {
        AddTaskQuickDialogV2(
            goals = goals.map { it.id to it.title },
            onDismiss = { showAddTask = false },
            onRequestAddGoal = { showAddGoal = true },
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

    if (showAddGoal) {
        AddGoalQuickDialog(
            onDismiss = { showAddGoal = false },
            onConfirm = { title, desc, targetDate ->
                if (title.isNotBlank()) {
                    viewModel.addGoal(title.trim(), desc.ifBlank { null }, targetDate = targetDate)
                }
                showAddGoal = false
            }
        )
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text("使い方のヒント") },
            text = {
                Column {
                    Text("・週間コンパス: 役割ごとに『追加/編集』で最優先ゴールを入力")
                    Text("・タスク: 左→右で進行中、右→左で完了")
                    Text("・ABC: チップをタップで優先度切替、↑↓で順番調整")
                    Text("・行ボタン: ➞繰越 / ✕削除 / @委任 / □時間ブロック")
                    Text("・ノート: 画面下で今日のメモを保存")
                }
            },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("閉じる") } }
        )
    }

    if (editingRoleId != null) {
        AlertDialog(
            onDismissRequest = { editingRoleId = null },
            title = { Text("週間コンパス: 役割の最優先ゴール") },
            text = { TextField(value = compassText, onValueChange = { compassText = it }, label = { Text("ゴール") }) },
            confirmButton = {
                TextButton(onClick = {
                    val roleId = editingRoleId!!
                    viewModel.upsertCompassItem(weekStart, roleId, compassText.trim(), themeTag = null, priority = 1)
                    editingRoleId = null
                }, enabled = compassText.isNotBlank()) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { editingRoleId = null }) { Text("閉じる") } }
        )
    }
}

@Composable
private fun WeeklyCompassPanel(
    roles: List<Pair<Long, String>>,
    items: List<Pair<Long, String>>, // roleId to goal
    onAddForRole: (Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Text("週間コンパス", style = MaterialTheme.typography.titleMedium, color = Color.Black)
        roles.forEach { (id, name) ->
            val goal = items.firstOrNull { it.first == id }?.second
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(name, modifier = Modifier.weight(0.3f), color = Color.Black)
                Text(goal ?: "未設定", modifier = Modifier.weight(0.6f), color = Color.DarkGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
private fun DelegateButton(onDelegate: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    TextButton(onClick = { open = true }) { Text("@ 委任") }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text("委任先") },
            text = { TextField(value = name, onValueChange = { name = it }, label = { Text("相手名またはメール") }) },
            confirmButton = {
                TextButton(onClick = { if (name.isNotBlank()) { onDelegate(name.trim()); open = false } }, enabled = name.isNotBlank()) { Text("送信") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("キャンセル") } }
        )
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
                    goals.forEachIndexed { index, (id, name) ->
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
    onDismiss: () -> Unit,
    onRequestAddGoal: () -> Unit,
    onConfirm: (Long?, String, String, Int, Long?, Int, Int, Int?) -> Unit,
) {
    var selectedGoalIndex by remember { mutableStateOf(0) }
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
                    Text("先にゴールを追加してください")
                    TextButton(onClick = onRequestAddGoal) { Text("ゴールを追加") }
                }
            } else {
                Column {
                    Text("ゴールを選択")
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
private fun WeeklyCompassPanelCompact(
    roles: List<Pair<Long, String>>,
    items: List<Pair<Long, String>>, // roleId to goal
    onAddForRole: (Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Text("週間コンパス", style = MaterialTheme.typography.titleMedium, color = Color.Black)
        val display = roles.take(2)
        val remain = (roles.size - display.size).coerceAtLeast(0)
        display.forEach { (id, name) ->
            val goal = items.firstOrNull { it.first == id }?.second
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(name, modifier = Modifier.weight(0.3f), color = Color.Black)
                Text(goal ?: "未設定", modifier = Modifier.weight(0.6f), color = Color.DarkGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

private fun weekStartMillis(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    // Assume week starts on Monday; TODO: make configurable
    val dow = cal.get(Calendar.DAY_OF_WEEK)
    val offset = when (dow) { Calendar.SUNDAY -> 6 else -> dow - Calendar.MONDAY }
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
