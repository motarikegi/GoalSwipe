@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity
import com.motarikegi.goalswipe.ui.navigation.TopBarNavigationIcon
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import java.util.Calendar

@Composable
fun MilestoneManagerScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    topBarActions: @Composable RowScope.() -> Unit = {},
) {
    val monthStart = remember { managerMonthStartMillis() }
    var planId by remember { mutableStateOf<Long?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(monthStart) {
        runCatching { viewModel.ensureMonthlyPlan(monthStart) }
            .onSuccess {
                planId = it
                loadError = null
            }
            .onFailure { t ->
                Log.e("GoalSwipe", "MilestoneManager ensureMonthlyPlan failed", t)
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
                    Log.e("GoalSwipe", "MilestoneManager observeMilestones failed", t)
                    loadError = t.message ?: t.javaClass.simpleName
                    value = emptyList()
                }
            } else {
                value = emptyList()
            }
        }

    val roles = viewModel.roles.collectAsState(initial = emptyList())
    val roleNameById = remember(roles.value) { roles.value.associate { it.id to it.name } }
    val goals = viewModel.goals.collectAsState(initial = emptyList())
    val activeGoalIds = remember(goals.value) { goals.value.map { it.id }.toSet() }
    val visibleMilestones = remember(milestones.value, activeGoalIds) {
        milestones.value.filter { it.goalId == null || it.goalId in activeGoalIds }
    }

    var showAdd by remember { mutableStateOf(false) }
    var addingTitle by remember { mutableStateOf("") }
    var addingStartDate by remember { mutableStateOf<Long?>(null) }
    var addingDueDate by remember { mutableStateOf<Long?>(null) }
    var editingMilestone by remember { mutableStateOf<MonthlyMilestoneEntity?>(null) }
    var archivingMilestone by remember { mutableStateOf<MonthlyMilestoneEntity?>(null) }
    var deletingMilestone by remember { mutableStateOf<MonthlyMilestoneEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("マイルストーン管理", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { TopBarNavigationIcon(onBack = onBack) },
                actions = topBarActions
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { showAdd = true }) { Text("＋マイルストーン") }
        }
    ) { padding ->
        LazyColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            loadError?.let { error ->
                item {
                    Text(
                        "読み込みエラー: $error",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
            if (visibleMilestones.isEmpty()) {
                item {
                    Text(
                        "マイルストーンはまだありません。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                items(visibleMilestones, key = { "manager-ms-${it.id}" }) { milestone ->
                    ListItem(
                        headlineContent = { Text(milestone.title) },
                        supportingContent = {
                            val roleName = milestone.roleId?.let { roleNameById[it] } ?: "未設定"
                            val startText = milestone.startDate?.let { managerFormatDate(it) } ?: "未設定"
                            val dueText = milestone.dueDate?.let { managerFormatDate(it) } ?: "未設定"
                            Text("役割: $roleName / 開始: $startText / 期日: $dueText", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        trailingContent = {
                            Row {
                                TextButton(onClick = { editingMilestone = milestone }) { Text("編集") }
                                TextButton(onClick = { archivingMilestone = milestone }) { Text("アーカイブ") }
                                TextButton(onClick = { deletingMilestone = milestone }) { Text("削除") }
                            }
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    if (showAdd && planId != null) {
        var selectedRoleIndex by remember(showAdd, roles.value) { mutableStateOf(if (roles.value.isEmpty()) -1 else 0) }
        var showAddStartDatePicker by remember(showAdd) { mutableStateOf(false) }
        var showAddDueDatePicker by remember(showAdd) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("マイルストーン追加") },
            text = {
                Column {
                    OutlinedTextField(value = addingTitle, onValueChange = { addingTitle = it }, label = { Text("タイトル") })
                    Spacer(Modifier.padding(vertical = 4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("開始: ${addingStartDate?.let { managerFormatDate(it) } ?: "未設定"}")
                        TextButton(onClick = { showAddStartDatePicker = true }) { Text("選択") }
                        TextButton(onClick = { addingStartDate = null }) { Text("クリア") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("期日: ${addingDueDate?.let { managerFormatDate(it) } ?: "未設定"}")
                        TextButton(onClick = { showAddDueDatePicker = true }) { Text("選択") }
                        TextButton(onClick = { addingDueDate = null }) { Text("クリア") }
                    }
                    Spacer(Modifier.padding(vertical = 4.dp))
                    Text("役割を選択")
                    if (roles.value.isEmpty()) {
                        Text("先に役割を追加してください", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            roles.value.forEachIndexed { index, role ->
                                FilterChip(
                                    selected = selectedRoleIndex == index,
                                    onClick = { selectedRoleIndex = index },
                                    label = { Text(role.name) },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val roleId = roles.value.getOrNull(selectedRoleIndex)?.id
                        viewModel.addMilestone(
                            planId = planId!!,
                            title = addingTitle.trim(),
                            startDate = addingStartDate,
                            dueDate = addingDueDate,
                            goalId = null,
                            roleId = roleId,
                        )
                        addingTitle = ""
                        addingStartDate = null
                        addingDueDate = null
                        showAdd = false
                    },
                    enabled = addingTitle.isNotBlank() && selectedRoleIndex >= 0
                ) { Text("追加") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("キャンセル") } }
        )

        if (showAddStartDatePicker) {
            val state = rememberDatePickerState(initialSelectedDateMillis = addingStartDate)
            DatePickerDialog(
                onDismissRequest = { showAddStartDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        addingStartDate = state.selectedDateMillis
                        showAddStartDatePicker = false
                    }) { Text("決定") }
                },
                dismissButton = { TextButton(onClick = { showAddStartDatePicker = false }) { Text("閉じる") } }
            ) { DatePicker(state = state) }
        }

        if (showAddDueDatePicker) {
            val state = rememberDatePickerState(initialSelectedDateMillis = addingDueDate)
            DatePickerDialog(
                onDismissRequest = { showAddDueDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        addingDueDate = state.selectedDateMillis
                        showAddDueDatePicker = false
                    }) { Text("決定") }
                },
                dismissButton = { TextButton(onClick = { showAddDueDatePicker = false }) { Text("閉じる") } }
            ) { DatePicker(state = state) }
        }
    }

    val milestoneToEdit = editingMilestone
    if (milestoneToEdit != null) {
        var editTitle by remember(milestoneToEdit.id) { mutableStateOf(milestoneToEdit.title) }
        var editStartDate by remember(milestoneToEdit.id) { mutableStateOf(milestoneToEdit.startDate) }
        var editDueDate by remember(milestoneToEdit.id) { mutableStateOf(milestoneToEdit.dueDate) }
        var showEditStartDatePicker by remember(milestoneToEdit.id) { mutableStateOf(false) }
        var showEditDueDatePicker by remember(milestoneToEdit.id) { mutableStateOf(false) }
        var selectedRoleIndex by remember(milestoneToEdit.id, roles.value) {
            mutableStateOf(roles.value.indexOfFirst { it.id == milestoneToEdit.roleId })
        }

        AlertDialog(
            onDismissRequest = { editingMilestone = null },
            title = { Text("マイルストーン編集") },
            text = {
                Column {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("タイトル") }
                    )
                    Spacer(Modifier.padding(vertical = 4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("開始: ${editStartDate?.let { managerFormatDate(it) } ?: "未設定"}")
                        TextButton(onClick = { showEditStartDatePicker = true }) { Text("選択") }
                        TextButton(onClick = { editStartDate = null }) { Text("クリア") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("期日: ${editDueDate?.let { managerFormatDate(it) } ?: "未設定"}")
                        TextButton(onClick = { showEditDueDatePicker = true }) { Text("選択") }
                        TextButton(onClick = { editDueDate = null }) { Text("クリア") }
                    }
                    Spacer(Modifier.padding(vertical = 4.dp))
                    Text("役割を選択")
                    if (roles.value.isEmpty()) {
                        Text("役割なし", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedRoleIndex == -1,
                                onClick = { selectedRoleIndex = -1 },
                                label = { Text("なし") }
                            )
                            roles.value.forEachIndexed { index, role ->
                                FilterChip(
                                    selected = selectedRoleIndex == index,
                                    onClick = { selectedRoleIndex = index },
                                    label = { Text(role.name) },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val roleId = roles.value.getOrNull(selectedRoleIndex)?.id
                        viewModel.updateMilestone(
                            milestone = milestoneToEdit,
                            title = editTitle.trim(),
                            startDate = editStartDate,
                            dueDate = editDueDate,
                            roleId = roleId
                        )
                        editingMilestone = null
                    },
                    enabled = editTitle.isNotBlank()
                ) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { editingMilestone = null }) { Text("キャンセル") } }
        )

        if (showEditStartDatePicker) {
            val state = rememberDatePickerState(initialSelectedDateMillis = editStartDate)
            DatePickerDialog(
                onDismissRequest = { showEditStartDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        editStartDate = state.selectedDateMillis
                        showEditStartDatePicker = false
                    }) { Text("決定") }
                },
                dismissButton = { TextButton(onClick = { showEditStartDatePicker = false }) { Text("閉じる") } }
            ) { DatePicker(state = state) }
        }

        if (showEditDueDatePicker) {
            val state = rememberDatePickerState(initialSelectedDateMillis = editDueDate)
            DatePickerDialog(
                onDismissRequest = { showEditDueDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        editDueDate = state.selectedDateMillis
                        showEditDueDatePicker = false
                    }) { Text("決定") }
                },
                dismissButton = { TextButton(onClick = { showEditDueDatePicker = false }) { Text("閉じる") } }
            ) { DatePicker(state = state) }
        }
    }

    val milestoneToArchive = archivingMilestone
    if (milestoneToArchive != null) {
        AlertDialog(
            onDismissRequest = { archivingMilestone = null },
            title = { Text("マイルストーンをアーカイブ") },
            text = { Text("「${milestoneToArchive.title}」をアーカイブします。紐づくタスクと今週目標も非表示になります。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.archiveMilestone(milestoneToArchive, archived = true)
                    archivingMilestone = null
                }) { Text("アーカイブ") }
            },
            dismissButton = { TextButton(onClick = { archivingMilestone = null }) { Text("キャンセル") } }
        )
    }

    val milestoneToDelete = deletingMilestone
    if (milestoneToDelete != null) {
        AlertDialog(
            onDismissRequest = { deletingMilestone = null },
            title = { Text("マイルストーンを削除") },
            text = { Text("「${milestoneToDelete.title}」を削除します。紐づく目標・タスク・今週目標も削除されます。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteMilestone(milestoneToDelete)
                    deletingMilestone = null
                }) { Text("削除") }
            },
            dismissButton = { TextButton(onClick = { deletingMilestone = null }) { Text("キャンセル") } }
        )
    }
}

private fun managerMonthStartMillis(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun managerFormatDate(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return "%04d-%02d-%02d".format(y, m, d)
}

