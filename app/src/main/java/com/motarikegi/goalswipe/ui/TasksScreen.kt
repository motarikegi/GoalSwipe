@file:OptIn(ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TaskListScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
) {
    val tasks by viewModel.pendingTasks.collectAsState(initial = emptyList())
    val totalXp by viewModel.totalXp.collectAsState(initial = 0)
    val goals by viewModel.goals.collectAsState(initial = emptyList())

    var showAddGoal by remember { mutableStateOf(false) }
    var showAddTask by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("GoalSwipe", color = Color.Black) },
                actions = {
                    Text("XP $totalXp", style = MaterialTheme.typography.labelLarge, color = Color.Black)
                    TextButton(onClick = { showAddGoal = true }) { Text("Add Goal", color = Color.Black) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { showAddTask = true }) { Text("Add Task", color = Color.Black) }
        },
        containerColor = Color.White
    ) { innerPadding ->
        Surface(color = Color.White) {
            Content(
                padding = innerPadding,
                modifier = modifier,
                state = TaskListState(tasks = tasks, goals = goals),
                onCompleteClick = { id -> viewModel.completeTask(id) }
            )
        }
    }

    if (showAddGoal) {
        AddGoalDialog(
            onDismiss = { showAddGoal = false },
            onConfirm = { title, desc, targetDateText ->
                if (title.isNotBlank()) {
                    Log.d("GoalSwipe", "UI onConfirm AddGoal: title=$title, date=$targetDateText")
                    viewModel.addGoal(
                        title = title,
                        description = desc.ifBlank { null },
                        targetDate = parseDateToMillis(targetDateText)
                    )
                }
                showAddGoal = false
            }
        )
    }

    if (showAddTask) {
        AddTaskDialog(
            goals = goals.map { it.id to it.title },
            onDismiss = { showAddTask = false },
            onConfirm = { goalId, title, note, xp, dueDateText ->
                if (title.isNotBlank() && goalId != null) {
                    Log.d("GoalSwipe", "UI onConfirm AddTask: goalId=$goalId, title=$title, xp=$xp, date=$dueDateText")
                    viewModel.addTask(
                        goalId = goalId,
                        title = title,
                        note = note.ifBlank { null },
                        xp = xp,
                        dueDate = parseDateToMillis(dueDateText)
                    )
                }
                showAddTask = false
            }
        )
    }
}

private data class TaskListState(
    val tasks: List<com.motarikegi.goalswipe.data.entity.TaskEntity>,
    val goals: List<com.motarikegi.goalswipe.data.entity.GoalEntity>,
)

@Composable
private fun Content(
    padding: PaddingValues,
    modifier: Modifier,
    state: TaskListState,
    onCompleteClick: (Long) -> Unit,
) {
    if (state.tasks.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "まだタスクがありません", color = Color.Black)
        }
    } else if (state.goals.isEmpty()) {
        LazyColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            items(state.tasks, key = { it.id }) { task ->
                val due = formatDate(task.dueDate)
                ListItem(
                    headlineContent = { Text(task.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.Black) },
                    supportingContent = {
                        val secondary = buildString {
                            if (!task.note.isNullOrBlank()) append(task.note)
                            if (due != null) {
                                if (isNotEmpty()) append("  ·  ")
                                append("期限: $due")
                            }
                        }
                        if (secondary.isNotBlank()) Text(secondary, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.DarkGray)
                    },
                    trailingContent = { Checkbox(checked = false, onCheckedChange = { onCompleteClick(task.id) }) }
                )
            }
        }
    } else {
        val grouped = state.tasks.groupBy { it.goalId }
        LazyColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            state.goals.forEach { goal ->
                val itemsForGoal = grouped[goal.id].orEmpty()
                if (itemsForGoal.isNotEmpty()) {
                    item(key = "header-${goal.id}") {
                        Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)) {
                            Text(text = goal.title, style = MaterialTheme.typography.titleMedium, color = Color.Black)
                            val dateText = formatDate(goal.targetDate)
                            if (dateText != null) {
                                Text(text = "目標日付: $dateText", style = MaterialTheme.typography.labelMedium, color = Color.DarkGray)
                            }
                        }
                        HorizontalDivider()
                    }
                    items(itemsForGoal, key = { it.id }) { task ->
                        val due = formatDate(task.dueDate)
                        ListItem(
                            headlineContent = { Text(task.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.Black) },
                            supportingContent = {
                                val secondary = buildString {
                                    if (!task.note.isNullOrBlank()) append(task.note)
                                    if (due != null) {
                                        if (isNotEmpty()) append("  ·  ")
                                        append("期限: $due")
                                    }
                                }
                                if (secondary.isNotBlank()) Text(secondary, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.DarkGray)
                            },
                            trailingContent = { Checkbox(checked = false, onCheckedChange = { onCompleteClick(task.id) }) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddGoalDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var dateMillis by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ゴールを追加") },
        text = {
            Column {
                TextField(value = title, onValueChange = { title = it }, label = { Text("タイトル") })
                TextField(value = desc, onValueChange = { desc = it }, label = { Text("説明 (任意)") })
                TextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("目標日付 YYYY-MM-DD (手入力可)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                )
                TextButton(onClick = { showDatePicker = true }, modifier = Modifier.padding(top = 4.dp)) {
                    Text("カレンダーから選択")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title.trim(), desc.trim(), dateText.trim()) }, enabled = title.isNotBlank()) { Text("追加") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateMillis = state.selectedDateMillis
                    dateText = formatDate(dateMillis) ?: ""
                    showDatePicker = false
                }) { Text("決定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("閉じる") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun AddTaskDialog(
    goals: List<Pair<Long, String>>,
    onDismiss: () -> Unit,
    onConfirm: (Long?, String, String, Int, String) -> Unit,
) {
    var selectedGoalIndex by remember { mutableStateOf(0) }
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var xpText by remember { mutableStateOf("10") }
    var dateText by remember { mutableStateOf("") }
    var dateMillis by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("タスクを追加") },
        text = {
            if (goals.isEmpty()) {
                Text("まずゴールを作成してください")
            } else {
                Column {
                    Text("ゴールを選択")
                    goals.forEachIndexed { index, pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { selectedGoalIndex = index }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedGoalIndex == index, onClick = { selectedGoalIndex = index })
                            Text(pair.second, modifier = Modifier.padding(start = 8.dp))
                        }
                    }

                    TextField(value = title, onValueChange = { title = it }, label = { Text("タスク名") })
                    TextField(value = note, onValueChange = { note = it }, label = { Text("説明 (任意)") })
                    TextField(
                        value = xpText,
                        onValueChange = { xpText = it.filter { ch -> ch.isDigit() }.ifBlank { "0" } },
                        label = { Text("XP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    TextField(
                        value = dateText,
                        onValueChange = { dateText = it },
                        label = { Text("期限 YYYY-MM-DD (手入力可)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                    )
                    TextButton(onClick = { showDatePicker = true }, modifier = Modifier.padding(top = 4.dp)) {
                        Text("カレンダーから選択")
                    }
                }
            }
        },
        confirmButton = {
            val enabled = goals.isNotEmpty() && title.isNotBlank()
            TextButton(onClick = {
                val goalId = goals.getOrNull(selectedGoalIndex)?.first
                val xp = xpText.toIntOrNull() ?: 0
                onConfirm(goalId, title.trim(), note.trim(), xp, dateText.trim())
            }, enabled = enabled) { Text("追加") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateMillis = state.selectedDateMillis
                    dateText = formatDate(dateMillis) ?: ""
                    showDatePicker = false
                }) { Text("決定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("閉じる") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

// Date utilities: parse and format YYYY-MM-DD in local time
private fun parseDateToMillis(text: String?): Long? {
    val t = text?.trim().orEmpty()
    if (t.isBlank()) return null
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        sdf.isLenient = false
        val date = sdf.parse(t)
        date?.time
    } catch (_: Throwable) {
        null
    }
}

private fun formatDate(millis: Long?): String? {
    if (millis == null) return null
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        sdf.format(java.util.Date(millis))
    } catch (_: Throwable) {
        null
    }
}
