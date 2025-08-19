package com.motarikegi.goalswipe.ui

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TaskListScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) {
        Log.d("GoalSwipe", "TaskListScreen composed")
    }

    val tasks by viewModel.pendingTasks.collectAsState(initial = emptyList())
    val totalXp by viewModel.totalXp.collectAsState(initial = 0)
    val goals by viewModel.goals.collectAsState(initial = emptyList())

    var showAddGoal by remember { mutableStateOf(false) }
    var showAddTask by remember { mutableStateOf(false) }

    var showDebugOverlay by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("GoalSwipe", color = Color.Black) },
                actions = {
                    Text(
                        "XP $totalXp",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.Black
                    )
                    TextButton(onClick = { showAddGoal = true }) { Text("Add Goal", color = Color.Black) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = Color.Black,
                    actionIconContentColor = Color.Black
                )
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
            if (showDebugOverlay) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFCC0000)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("UI LOADED", color = Color.White)
                }
                LaunchedEffect(Unit) {
                    delay(1500)
                    showDebugOverlay = false
                }
            }
        }
    }

    if (showAddGoal) {
        AddGoalDialog(
            onDismiss = { showAddGoal = false },
            onConfirm = { title, desc, targetDateText ->
                if (title.isNotBlank()) {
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
            modifier = modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "まだタスクがありません", color = Color.Black)
        }
    } else if (state.goals.isEmpty()) {
        // Goals not loaded yet or none exist: show ungrouped list for visibility
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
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
                    trailingContent = {
                        Checkbox(checked = false, onCheckedChange = { onCompleteClick(task.id) })
                    }
                )
            }
        }
    } else {
        val grouped = state.tasks.groupBy { it.goalId }
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            state.goals.forEach { goal ->
                val itemsForGoal = grouped[goal.id].orEmpty()
                if (itemsForGoal.isNotEmpty()) {
                    item(key = "header-${goal.id}") {
                        Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)) {
                            Text(text = goal.title, style = MaterialTheme.typography.titleMedium, color = Color.Black)
                            val dateText = formatDate(goal.targetDate)
                            if (dateText != null) {
                                Text(text = "目標期限: $dateText", style = MaterialTheme.typography.labelMedium, color = Color.DarkGray)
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
                            trailingContent = {
                                Checkbox(checked = false, onCheckedChange = { onCompleteClick(task.id) })
                            }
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
                    label = { Text("目標期限 YYYY-MM-DD (任意)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title.trim(), desc.trim(), dateText.trim()) }, enabled = title.isNotBlank()) { Text("追加") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        }
    )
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
                        Row(modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedGoalIndex = index }
                            .padding(vertical = 4.dp)) {
                            RadioButton(selected = selectedGoalIndex == index, onClick = { selectedGoalIndex = index })
                            Text(pair.second, modifier = Modifier.padding(start = 8.dp))
                        }
                    }

                    TextField(value = title, onValueChange = { title = it }, label = { Text("タスク名") })
                    TextField(value = note, onValueChange = { note = it }, label = { Text("メモ (任意)") })
                    TextField(
                        value = xpText,
                        onValueChange = { xpText = it.filter { ch -> ch.isDigit() }.ifBlank { "0" } },
                        label = { Text("XP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    TextField(
                        value = dateText,
                        onValueChange = { dateText = it },
                        label = { Text("期限 YYYY-MM-DD (任意)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                    )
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

// (java.time版の重複定義を削除しました)
