@file:OptIn(ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui
import com.motarikegi.goalswipe.R

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.data.entity.GoalEntity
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
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var deletingTask by remember { mutableStateOf<TaskEntity?>(null) }
    val goalOptions = remember(goals) { goals.map { it.id to it.title } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("GoalSwipe") },
                actions = {
                    Text("XP $totalXp", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { showAddGoal = true }) { Text("Add Goal") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { showAddTask = true }) { Text("Add Task") }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Surface(color = MaterialTheme.colorScheme.background) {
            Content(
                padding = innerPadding,
                modifier = modifier,
                state = TaskListState(tasks = tasks, goals = goals),
                onCompleteClick = { id -> viewModel.completeTask(id) },
                onEditClick = { editingTask = it },
                onDeleteClick = { deletingTask = it }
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
            goals = goalOptions,
            onDismiss = { showAddTask = false },
            onConfirm = { goalId, title, note, xp, startDateText, dueDateText ->
                if (title.isNotBlank() && goalId != null) {
                    Log.d("GoalSwipe", "UI onConfirm AddTask: goalId=$goalId, title=$title, xp=$xp, date=$dueDateText")
                    val startAt = parseDateToMillis(startDateText)
                    val dueAt = parseDateToMillis(dueDateText)
                    viewModel.addTask(
                        goalId = goalId,
                        title = title,
                        note = note.ifBlank { null },
                        xp = xp,
                        dueDate = dueAt,
                        startAt = startAt,
                        endAt = dueAt,
                    )
                }
                showAddTask = false
            }
        )
    }
    if (editingTask != null) {
        val taskToEdit = editingTask!!
        EditTaskDialog(
            goals = goalOptions,
            task = taskToEdit,
            onDismiss = { editingTask = null },
            onConfirm = { goalId, title, note, xp, startDateText, dueDateText ->
                if (title.isNotBlank() && goalId != null) {
                    viewModel.updateTask(
                        taskToEdit.copy(
                            goalId = goalId,
                            title = title,
                            note = note.ifBlank { null },
                            xp = xp,
                            start = parseDateToMillis(startDateText),
                            dueDate = parseDateToMillis(dueDateText),
                            end = parseDateToMillis(dueDateText),
                        )
                    )
                }
                editingTask = null
            }
        )
    }

    if (deletingTask != null) {
        val taskToDelete = deletingTask!!
        AlertDialog(
            onDismissRequest = { deletingTask = null },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTask(taskToDelete)
                    deletingTask = null
                }) { Text(stringResource(id = R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deletingTask = null }) { Text(stringResource(id = R.string.common_cancel)) }
            },
            title = { Text(stringResource(id = R.string.task_delete_confirm_title)) },
            text = { Text(stringResource(id = R.string.task_delete_confirm_message, taskToDelete.title)) },
        )
    }
}

private data class TaskListState(
    val tasks: List<TaskEntity>,
    val goals: List<GoalEntity>,
)

@Composable
private fun Content(
    padding: PaddingValues,
    modifier: Modifier,
    state: TaskListState,
    onCompleteClick: (Long) -> Unit,
    onEditClick: (TaskEntity) -> Unit,
    onDeleteClick: (TaskEntity) -> Unit,
) {
    if (state.tasks.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "まだタスクがありません")
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "右下の追加ボタンからタスクを作成できます",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else if (state.goals.isEmpty()) {
        LazyColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            items(state.tasks, key = { it.id }) { task ->
                val start = formatDate(task.start) ?: "未設定"
                val due = formatDate(task.dueDate ?: task.end)
                var menuExpanded by remember { mutableStateOf(false) }
                ListItem(
                    modifier = Modifier.clickable { onEditClick(task) },
                    headlineContent = { Text(task.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        val secondary = buildTaskSecondaryText(task.note, start, due)
                        if (secondary.isNotBlank()) {
                            Text(secondary, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = false, onCheckedChange = {
                                onCompleteClick(task.id)
                            })
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = stringResource(id = R.string.task_more_actions)
                                )
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(id = R.string.action_edit)) },
                                    onClick = {
                                        menuExpanded = false
                                        onEditClick(task)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(id = R.string.action_delete)) },
                                    onClick = {
                                        menuExpanded = false
                                        onDeleteClick(task)
                                    }
                                )
                            }
                        }
                    }
                )
            }
        }
    } else {
        val grouped = state.tasks.groupBy { it.goalId }
        LazyColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            state.goals.forEach { goal ->
                val itemsForGoal = grouped[goal.id].orEmpty()
                if (itemsForGoal.isNotEmpty()) {
                    item(key = "header-") {
                        Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)) {
                            Text(text = goal.title, style = MaterialTheme.typography.titleMedium)
                            val dateText = formatDate(goal.targetDate)
                            if (dateText != null) {
                                Text(text = "目標日付: ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider()
                    }
                    items(itemsForGoal, key = { it.id }) { task ->
                        val start = formatDate(task.start) ?: "未設定"
                        val due = formatDate(task.dueDate ?: task.end)
                        var menuExpanded by remember { mutableStateOf(false) }
                        ListItem(
                            modifier = Modifier.clickable { onEditClick(task) },
                            headlineContent = { Text(task.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = {
                                val secondary = buildTaskSecondaryText(task.note, start, due)
                                if (secondary.isNotBlank()) {
                                    Text(secondary, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = false, onCheckedChange = {
                                        onCompleteClick(task.id)
                                    })
                                    IconButton(onClick = { menuExpanded = true }) {
                                        Icon(
                                            imageVector = Icons.Filled.MoreVert,
                                            contentDescription = stringResource(id = R.string.task_more_actions)
                                        )
                                    }
                                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(id = R.string.action_edit)) },
                                            onClick = {
                                                menuExpanded = false
                                                onEditClick(task)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(id = R.string.action_delete)) },
                                            onClick = {
                                                menuExpanded = false
                                                onDeleteClick(task)
                                            }
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

internal fun buildTaskSecondaryText(note: String?, startDate: String?, dueDate: String?): String {
    return buildString {
        if (!note.isNullOrBlank()) {
            append(note)
        }
        if (!startDate.isNullOrBlank()) {
            if (isNotEmpty()) append("  ・  ")
            append("開始: ")
            append(startDate)
        }
        if (!dueDate.isNullOrBlank()) {
            if (isNotEmpty()) append("  ・  ")
            append("期限: ")
            append(dueDate)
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
    onConfirm: (Long?, String, String, Int, String, String) -> Unit,
) {
    TaskEditorDialog(
        goals = goals,
        initialGoalId = null,
        initialTitle = "",
        initialNote = "",
        initialXp = 10,
        initialStartDateMillis = null,
        initialDueDateMillis = null,
        dialogTitle = stringResource(id = R.string.task_dialog_add_title),
        confirmLabel = stringResource(id = R.string.task_dialog_add_confirm),
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

@Composable
private fun EditTaskDialog(
    goals: List<Pair<Long, String>>,
    task: TaskEntity,
    onDismiss: () -> Unit,
    onConfirm: (Long?, String, String, Int, String, String) -> Unit,
) {
    TaskEditorDialog(
        goals = goals,
        initialGoalId = task.goalId,
        initialTitle = task.title,
        initialNote = task.note.orEmpty(),
        initialXp = task.xp,
        initialStartDateMillis = task.start,
        initialDueDateMillis = task.dueDate ?: task.end,
        dialogTitle = stringResource(id = R.string.task_dialog_edit_title),
        confirmLabel = stringResource(id = R.string.task_dialog_edit_confirm),
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

@Composable
private fun TaskEditorDialog(
    goals: List<Pair<Long, String>>,
    initialGoalId: Long?,
    initialTitle: String,
    initialNote: String,
    initialXp: Int,
    initialStartDateMillis: Long?,
    initialDueDateMillis: Long?,
    dialogTitle: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (Long?, String, String, Int, String, String) -> Unit,
) {
    val defaultIndex = remember(goals, initialGoalId) {
        if (goals.isEmpty()) 0 else {
            initialGoalId?.let { id ->
                goals.indexOfFirst { it.first == id }.takeIf { it >= 0 } ?: 0
            } ?: 0
        }
    }
    var selectedGoalIndex by remember(goals, initialGoalId) { mutableStateOf(defaultIndex) }
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var note by remember(initialNote) { mutableStateOf(initialNote) }
    var xpText by remember(initialXp) { mutableStateOf(initialXp.toString()) }
    var startDateText by remember(initialStartDateMillis) { mutableStateOf(initialStartDateMillis?.let { formatDate(it) ?: "" } ?: "") }
    var startDateMillis by remember(initialStartDateMillis) { mutableStateOf(initialStartDateMillis) }
    var dueDateText by remember(initialDueDateMillis) { mutableStateOf(initialDueDateMillis?.let { formatDate(it) ?: "" } ?: "") }
    var dueDateMillis by remember(initialDueDateMillis) { mutableStateOf(initialDueDateMillis) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }

    val dateValidationError = remember(startDateText, dueDateText) {
        validateTaskDateInput(startDateText = startDateText, dueDateText = dueDateText)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            if (goals.isEmpty()) {
                Text("まずゴールを作成してください")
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
                    TextField(value = note, onValueChange = { note = it }, label = { Text("説明 (任意)") })
                    TextField(
                        value = xpText,
                        onValueChange = { xpText = it.filter { ch -> ch.isDigit() }.ifBlank { "0" } },
                        label = { Text("XP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    TextField(
                        value = startDateText,
                        onValueChange = { startDateText = it },
                        label = { Text("開始日 YYYY-MM-DD (手入力可)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                    )
                    TextButton(onClick = { showStartDatePicker = true }, modifier = Modifier.padding(top = 4.dp)) {
                        Text("開始日をカレンダーから選択")
                    }
                    TextField(
                        value = dueDateText,
                        onValueChange = { dueDateText = it },
                        label = { Text("終了日 YYYY-MM-DD (手入力可)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                    )
                    TextButton(onClick = { showDueDatePicker = true }, modifier = Modifier.padding(top = 4.dp)) {
                        Text("終了日をカレンダーから選択")
                    }

                    if (dateValidationError != null) {
                        Text(
                            text = dateValidationError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            val enabled = goals.isNotEmpty() && title.isNotBlank() && dateValidationError == null
            TextButton(
                onClick = {
                    val goalId = goals.getOrNull(selectedGoalIndex)?.first
                    val xp = xpText.toIntOrNull() ?: 0
                    onConfirm(goalId, title.trim(), note.trim(), xp, startDateText.trim(), dueDateText.trim())
                },
                enabled = enabled
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(id = R.string.common_cancel)) }
        }
    )

    if (showStartDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = startDateMillis)
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    startDateMillis = state.selectedDateMillis
                    startDateText = formatDate(startDateMillis) ?: ""
                    showStartDatePicker = false
                }) { Text("決定") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("閉じる") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showDueDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dueDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dueDateMillis = state.selectedDateMillis
                    dueDateText = formatDate(dueDateMillis) ?: ""
                    showDueDatePicker = false
                }) { Text("決定") }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text("閉じる") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
// Date utilities: parse and format YYYY-MM-DD in local time
internal const val MIN_SUPPORTED_DATE_MILLIS_UI = 0L
internal const val MAX_SUPPORTED_DATE_MILLIS_UI = 4102444800000L

internal fun validateTaskDateInput(startDateText: String, dueDateText: String): String? {
    val trimmedStart = startDateText.trim()
    val trimmedDue = dueDateText.trim()
    val startAt = parseDateToMillis(trimmedStart)
    val dueAt = parseDateToMillis(trimmedDue)

    if (trimmedStart.isNotEmpty() && startAt == null) {
        return "開始日は YYYY-MM-DD 形式で入力してください"
    }
    if (trimmedDue.isNotEmpty() && dueAt == null) {
        return "終了日は YYYY-MM-DD 形式で入力してください"
    }
    if (startAt != null && startAt !in MIN_SUPPORTED_DATE_MILLIS_UI..MAX_SUPPORTED_DATE_MILLIS_UI) {
        return "開始日は 1970-01-01 から 2100-01-01 の範囲で入力してください"
    }
    if (dueAt != null && dueAt !in MIN_SUPPORTED_DATE_MILLIS_UI..MAX_SUPPORTED_DATE_MILLIS_UI) {
        return "終了日は 1970-01-01 から 2100-01-01 の範囲で入力してください"
    }
    if (startAt != null && dueAt != null && startAt > dueAt) {
        return "開始日は終了日以前にしてください"
    }
    return null
}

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















