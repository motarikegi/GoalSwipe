@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    LaunchedEffect(monthStart) { planId = viewModel.ensureMonthlyPlan(monthStart) }
    val milestones: State<List<com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity>> =
        produceState(initialValue = emptyList(), key1 = planId) {
            if (planId != null) {
                viewModel.observeMilestones(planId!!).collect { value = it }
            } else value = emptyList()
        }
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
        TopAppBar(title = { Text("月間プラン", color = Color.Black) }, navigationIcon = {
            if (onBack != null) TextButton(onClick = onBack) { Text("戻る", color = Color.Black) }
        })
    }, floatingActionButton = {
        FloatingActionButton(onClick = { showAdd = true }) { Text("+") }
    }) { padding ->
        LazyColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            if (unallocatedGoals.isNotEmpty()) {
                item {
                    Card(modifier = Modifier.padding(8.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("未配分の目標が ${unallocatedGoals.size} 件あります", color = Color(0xFF8C0009))
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    // 簡易配分: 未配分目標をマイルストーンとして追加
                                    val pid = planId
                                    if (pid != null) {
                                        unallocatedGoals.take(3).forEach { g ->
                                            viewModel.addMilestone(pid, title = "配分: ${g.title}", dueDate = g.targetDate, goalId = g.id)
                                        }
                                    }
                                }) { Text("配分") }
                            }
                        }
                    }
                }
            }
            item { Text("Master Task List", style = MaterialTheme.typography.titleMedium, color = Color.Black, modifier = Modifier.padding(8.dp)) }
            item {
                Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = importantOnly, onClick = { importantOnly = !importantOnly }, label = { Text("重要のみ") })
                    FilterChip(selected = noDueOnly, onClick = { noDueOnly = !noDueOnly }, label = { Text("未期限のみ") })
                }
            }
            items(master, key = { it.id }) { t ->
                ListItem(
                    headlineContent = { Text(t.title, color = Color.Black) },
                    supportingContent = {
                        Text(
                            (t.dueDate?.let { "期日: " + formatDate(it) } ?: "未期限(重要)"),
                            color = Color.DarkGray
                        )
                    },
                )
                Divider()
            }
            item { Spacer(Modifier.height(12.dp)) }
            item { Text("マイルストーン", style = MaterialTheme.typography.titleMedium, color = Color.Black, modifier = Modifier.padding(8.dp)) }
            items(milestones.value, key = { it.id }) { m ->
                ListItem(
                    headlineContent = { Text(m.title, color = Color.Black) },
                    supportingContent = { Text("期日: " + (m.dueDate?.let { formatDate(it) } ?: "未設定"), color = Color.DarkGray) },
                )
                Divider()
            }
        }
    }

    if (showAdd && planId != null) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("マイルストーン追加") },
            text = { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("タイトル") }) },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        // 簡易: 期日/Goal選択は省略
                        viewModel.addMilestone(planId!!, title.trim(), dueDate = null, goalId = null)
                        title = ""
                    }
                    showAdd = false
                }, enabled = title.isNotBlank()) { Text("追加") }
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
