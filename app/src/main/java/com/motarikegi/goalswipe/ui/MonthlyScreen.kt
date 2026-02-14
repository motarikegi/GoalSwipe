@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import java.util.Calendar
import com.motarikegi.goalswipe.data.entity.GoalEntity
import com.motarikegi.goalswipe.data.entity.TaskEntity

@Composable
fun MonthlyScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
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
    val milestones: State<List<com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity>> =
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
    val roles = viewModel.roles.collectAsState(initial = emptyList())
    val roleNameById = remember(roles.value) { roles.value.associate { it.id to it.name } }
    val masterAll = viewModel.monthlyMaster(monthStart).collectAsState(initial = emptyList())
    val goals = viewModel.goals.collectAsState(initial = emptyList())
    val pendingTasks = viewModel.pendingTasks.collectAsState(initial = emptyList())

    // Filters
    var importantOnly by remember { mutableStateOf(false) }
    var noDueOnly by remember { mutableStateOf(false) }
    val master = remember(masterAll.value, importantOnly, noDueOnly) {
        masterAll.value.filter { t ->
            (!importantOnly || t.importance >= 2) && (!noDueOnly || t.dueDate == null)
        }
    }

    // Unallocated/overdue detection (simple): goals with targetDate in current month that have 0 pending tasks
    val unallocatedGoals: List<GoalEntity> = remember(goals.value, pendingTasks.value, monthStart) {
        val monthEnd = Calendar.getInstance().apply { timeInMillis = monthStart; add(Calendar.MONTH, 1) }.timeInMillis
        val gInMonth = goals.value.filter { it.targetDate != null && it.targetDate!! in monthStart until monthEnd }
        val tasksByGoal: Map<Long, List<TaskEntity>> = pendingTasks.value.groupBy { it.goalId }
        gInMonth.filter { g -> (tasksByGoal[g.id]?.isNotEmpty() != true) }
    }

    var showAdd by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }

    Scaffold(topBar = {
        TopAppBar(title = { Text("月間プラン") }, navigationIcon = {
            if (onBack != null) TextButton(onClick = onBack) { Text("戻る") }
        })
    }, floatingActionButton = {
        FloatingActionButton(onClick = { showAdd = true }) { Text("+") }
    }) { padding ->
        LazyColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            loadError?.let { error ->
                item {
                    Card(modifier = Modifier.padding(8.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("月間データの読み込みでエラーが発生しました。", color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(6.dp))
                            Text(error, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (unallocatedGoals.isNotEmpty()) {
                item {
                    Card(modifier = Modifier.padding(8.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("未配分の目標が ${unallocatedGoals.size} 件あります", color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    // 簡易配分: 未配分目標をマイルストーンとして追加
                                    val pid = planId
                                    if (pid != null) {
                                        unallocatedGoals.take(3).forEach { g ->
                                            viewModel.addMilestone(
                                                planId = pid,
                                                title = "配分: ${g.title}",
                                                dueDate = g.targetDate,
                                                goalId = g.id,
                                                roleId = null,
                                            )
                                        }
                                    }
                                }) { Text("配分") }
                            }
                        }
                    }
                }
            }
            item { Text("Master Task List", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(8.dp)) }
            item {
                Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = importantOnly, onClick = { importantOnly = !importantOnly }, label = { Text("重要のみ") })
                    FilterChip(selected = noDueOnly, onClick = { noDueOnly = !noDueOnly }, label = { Text("未期限のみ") })
                }
            }
            items(master, key = { "task-${it.id}" }) { t ->
                ListItem(
                    headlineContent = { Text(t.title) },
                    supportingContent = {
                        Text(
                            (t.dueDate?.let { "期日: " + formatDate(it) } ?: "未期限(重要)"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                )
                Divider()
            }
            item { Spacer(Modifier.height(12.dp)) }
            item { Text("マイルストーン", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(8.dp)) }
            items(milestones.value, key = { "milestone-${it.id}" }) { m ->
                ListItem(
                    headlineContent = { Text(m.title) },
                    supportingContent = {
                        val roleName = m.roleId?.let { roleNameById[it] } ?: "未設定"
                        Text(
                            "役割: $roleName / 期日: " + (m.dueDate?.let { formatDate(it) } ?: "未設定"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                )
                Divider()
            }
        }
    }

    if (showAdd && planId != null) {
        var selectedRoleIndex by remember(showAdd, roles.value) { mutableStateOf(if (roles.value.isEmpty()) -1 else 0) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("マイルストーン追加") },
            text = {
                Column {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("タイトル") })
                    Spacer(Modifier.height(8.dp))
                    Text("役割を選択")
                    if (roles.value.isEmpty()) {
                        Text("先に役割を追加してください", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        roles.value.forEachIndexed { index, role ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                FilterChip(
                                    selected = selectedRoleIndex == index,
                                    onClick = { selectedRoleIndex = index },
                                    label = { Text(role.name) },
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        val roleId = roles.value.getOrNull(selectedRoleIndex)?.id
                        viewModel.addMilestone(
                            planId = planId!!,
                            title = title.trim(),
                            dueDate = null,
                            goalId = null,
                            roleId = roleId,
                        )
                        title = ""
                    }
                    showAdd = false
                }, enabled = title.isNotBlank() && selectedRoleIndex >= 0) { Text("追加") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("キャンセル") } }
        )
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
    val y = cal.get(Calendar.YEAR); val m = cal.get(Calendar.MONTH) + 1; val d = cal.get(Calendar.DAY_OF_MONTH)
    return "%04d-%02d-%02d".format(y, m, d)
}

