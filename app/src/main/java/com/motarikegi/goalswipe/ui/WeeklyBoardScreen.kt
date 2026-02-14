@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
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
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.data.entity.TaskEntity
import com.motarikegi.goalswipe.data.entity.WeeklyGoalEntity
import com.motarikegi.goalswipe.data.pref.UserPrefs
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import java.util.Calendar

@Composable
fun WeeklyBoardScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val roles by viewModel.roles.collectAsState(initial = emptyList())
    val values by viewModel.repositoryValues().collectAsState(initial = emptyList())
    val context = LocalContext.current
    val weekStart = remember { weekStartMillis(context) }
    val monthStart = remember(weekStart) {
        Calendar.getInstance().apply {
            timeInMillis = weekStart
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    var planId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(monthStart) { planId = viewModel.ensureMonthlyPlan(monthStart) }

    val milestones: State<List<com.motarikegi.goalswipe.data.entity.MonthlyMilestoneEntity>> =
        produceState(initialValue = emptyList(), key1 = planId) {
            if (planId != null) {
                viewModel.observeMilestones(planId!!).collect { value = it }
            } else value = emptyList()
        }
    val milestoneById = remember(milestones.value) { milestones.value.associateBy { it.id } }

    val weeklyGoals by viewModel.weeklyGoals(weekStart).collectAsState(initial = emptyList())
    val weeklyGoalById = remember(weeklyGoals) { weeklyGoals.associateBy { it.id } }
    val valueNameById = remember(values) { values.associate { it.id to it.name } }
    val links by viewModel.weeklyGoalTaskLinks().collectAsState(initial = emptyList())
    val linkedTaskIdsByWeeklyGoal = remember(links) {
        links.groupBy { it.weeklyGoalId }
            .mapValues { (_, xs) -> xs.map { it.taskId }.toSet() }
    }

    val pendingTasks by viewModel.pendingTasks.collectAsState(initial = emptyList())
    val completedTasks by viewModel.completedTasks.collectAsState(initial = emptyList())
    val allTasks = remember(pendingTasks, completedTasks) {
        (pendingTasks + completedTasks).distinctBy { it.id }
    }
    val taskById = remember(allTasks) { allTasks.associateBy { it.id } }
    val compass by viewModel.compass(weekStart).collectAsState(initial = emptyList())

    var editingRoleId by remember { mutableStateOf<Long?>(null) }
    var editingGoal by remember { mutableStateOf<WeeklyGoalEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var linkingWeeklyGoalId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("今週の目標") },
                navigationIcon = {
                    if (onBack != null) {
                        TextButton(onClick = onBack) { Text("戻る") }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            item {
                CardSection {
                    Text("月間マイルストーンから、今週集中する目標を選びます。")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "今週目標: ${weeklyGoals.size}件 / 役割: ${roles.size}件",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.syncCompassFromWeeklyGoals(weekStart) },
                        enabled = weeklyGoals.isNotEmpty()
                    ) { Text("最優先アクションへ同期") }
                }
            }

            item {
                Text(
                    "役割別の最優先アクション",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            items(compass, key = { "compass-${it.id}" }) { c ->
                val roleName = roles.firstOrNull { it.id == c.roleId }?.name ?: "Role"
                val resolved = c.sourceWeeklyGoalId?.let { weeklyGoalById[it]?.title } ?: c.goal
                ListItem(
                    headlineContent = { Text(roleName) },
                    supportingContent = { Text("最優先: $resolved", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                )
                Divider()
            }
            if (compass.isEmpty()) {
                item {
                    Text(
                        "最優先アクションは未設定です。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }

            item {
                Text(
                    "各役割の今週目標",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
            items(roles, key = { "role-${it.id}" }) { role ->
                val roleGoals = weeklyGoals.filter { g -> g.roleId == role.id }
                ListItem(
                    headlineContent = { Text(role.name) },
                    supportingContent = {
                        Column {
                            if (roleGoals.isEmpty()) {
                                Text("未設定", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                roleGoals.forEach { g ->
                                    val linkedMilestone = g.goalId?.let { id ->
                                        milestoneById[id] ?: milestones.value.firstOrNull { it.goalId == id }
                                    }
                                    val linkedTaskIds = linkedTaskIdsByWeeklyGoal[g.id].orEmpty()
                                    val linkedTasks = linkedTaskIds.mapNotNull { taskById[it] }
                                    val selectedCompass = compass.firstOrNull { it.roleId == role.id }
                                    val linkedValue = g.valueId?.let { valueNameById[it] }
                                    val isSelected = when {
                                        selectedCompass?.sourceWeeklyGoalId != null -> selectedCompass.sourceWeeklyGoalId == g.id
                                        else -> selectedCompass?.goal == g.title
                                    }

                                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                        Text("・${g.title}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (!linkedMilestone?.title.isNullOrBlank()) {
                                            Text(
                                                "  ↳ 月間マイルストーン: ${linkedMilestone?.title}",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            "  ↳ 紐づけタスク: ${linkedTasks.size}件",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!linkedValue.isNullOrBlank()) {
                                            Text(
                                                "  ↳ 価値観: $linkedValue",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        linkedTasks.take(2).forEach { task ->
                                            Text(
                                                "     ・${task.title}",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            TextButton(
                                                onClick = {
                                                    viewModel.upsertCompassItem(
                                                        weekStart = weekStart,
                                                        roleId = role.id,
                                                        goal = g.title,
                                                        themeTag = "weekly_goal",
                                                        priority = 1,
                                                        sourceWeeklyGoalId = g.id
                                                    )
                                                },
                                                enabled = !isSelected
                                            ) { Text(if (isSelected) "設定中" else "最優先に設定") }

                                            TextButton(onClick = { linkingWeeklyGoalId = g.id }) { Text("タスク紐づけ") }
                                            TextButton(onClick = {
                                                editingRoleId = role.id
                                                editingGoal = g
                                                showEditor = true
                                            }) { Text("編集") }

                                            val milestoneGoalId = linkedMilestone?.goalId ?: g.goalId
                                            TextButton(
                                                onClick = {
                                                    if (milestoneGoalId != null) {
                                                        viewModel.createTaskForWeeklyGoal(
                                                            weeklyGoalId = g.id,
                                                            goalId = milestoneGoalId,
                                                            title = g.title,
                                                            note = "今週目標から起票",
                                                            dueDate = null,
                                                            urgency = 1,
                                                            importance = 2,
                                                            estimateMin = 60,
                                                        )
                                                    }
                                                },
                                                enabled = milestoneGoalId != null
                                            ) { Text("タスク化") }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    trailingContent = {
                        TextButton(onClick = {
                            editingRoleId = role.id
                            editingGoal = null
                            showEditor = true
                        }) { Text("追加") }
                    }
                )
                Divider()
            }
        }
    }

    if (showEditor && editingRoleId != null) {
        val roleScopedMilestones = milestones.value
            .filter { it.roleId == null || it.roleId == editingRoleId }
            .map { it.id to it.title }
        WeeklyGoalEditorDialog(
            goals = roleScopedMilestones,
            values = values.map { it.id to it.name },
            initialGoal = editingGoal,
            onDismiss = {
                showEditor = false
                editingGoal = null
            },
            onConfirm = { title, goalId, valueId, priority ->
                if (title.isNotBlank()) {
                    viewModel.upsertWeeklyGoal(
                        weeklyGoalId = editingGoal?.id,
                        weekStart = weekStart,
                        roleId = editingRoleId!!,
                        goalId = goalId,
                        valueId = valueId,
                        title = title.trim(),
                        notes = null,
                        priority = priority,
                        status = "open",
                    )
                }
                showEditor = false
                editingGoal = null
            }
        )
    }

    val targetGoal = linkingWeeklyGoalId?.let { weeklyGoalById[it] }
    if (targetGoal != null) {
        val selectedIds = linkedTaskIdsByWeeklyGoal[targetGoal.id].orEmpty()
        val linkedMilestoneGoalId = targetGoal.goalId?.let { milestoneById[it]?.goalId }
        val candidates = remember(pendingTasks, linkedMilestoneGoalId) {
            pendingTasks.sortedWith(
                compareBy<TaskEntity> { if (linkedMilestoneGoalId != null && it.goalId == linkedMilestoneGoalId) 0 else 1 }
                    .thenBy { it.dueDate ?: Long.MAX_VALUE }
                    .thenBy { it.id }
            )
        }
        WeeklyGoalTaskLinkDialog(
            weeklyGoal = targetGoal,
            candidates = candidates,
            selectedTaskIds = selectedIds,
            onDismiss = { linkingWeeklyGoalId = null },
            onConfirm = { taskIds ->
                viewModel.setWeeklyGoalTasks(targetGoal.id, taskIds)
                linkingWeeklyGoalId = null
            }
        )
    }

    if (onBack != null) {
        BackHandler { onBack() }
    }
}

@Composable
private fun CardSection(content: @Composable () -> Unit) {
    androidx.compose.material3.Card(modifier = Modifier.padding(8.dp)) {
        Column(modifier = Modifier.padding(12.dp)) { content() }
    }
}

@Composable
private fun WeeklyGoalEditorDialog(
    goals: List<Pair<Long, String>>,
    values: List<Pair<Long, String>>,
    initialGoal: WeeklyGoalEntity? = null,
    onDismiss: () -> Unit,
    onConfirm: (String, Long?, Long?, Int) -> Unit,
) {
    val initialGoalIndex = remember(initialGoal?.id, goals) {
        initialGoal?.goalId?.let { gid ->
            goals.indexOfFirst { it.first == gid }.takeIf { it >= 0 }
        } ?: -1
    }
    val initialValueIndex = remember(initialGoal?.id, values) {
        initialGoal?.valueId?.let { vid ->
            values.indexOfFirst { it.first == vid }.takeIf { it >= 0 }
        } ?: -1
    }
    var title by remember(initialGoal?.id) { mutableStateOf(initialGoal?.title.orEmpty()) }
    var selectedGoalIndex by remember(initialGoal?.id, goals) { mutableStateOf(initialGoalIndex) }
    var selectedValueIndex by remember(initialGoal?.id, values) { mutableStateOf(initialValueIndex) }
    var priority by remember(initialGoal?.id) { mutableStateOf(initialGoal?.priority ?: 1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialGoal == null) "今週目標を追加" else "今週目標を編集") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                TextField(value = title, onValueChange = { title = it }, label = { Text("目標タイトル") })
                Spacer(Modifier.height(8.dp))
                Text("紐づける月間マイルストーン（任意）")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedGoalIndex == -1,
                        onClick = { selectedGoalIndex = -1 },
                        label = { Text("なし") },
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    goals.forEachIndexed { index, pair ->
                        FilterChip(
                            selected = selectedGoalIndex == index,
                            onClick = { selectedGoalIndex = index },
                            label = { Text(pair.second) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("価値観（任意）")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedValueIndex == -1,
                        onClick = { selectedValueIndex = -1 },
                        label = { Text("なし") },
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    values.forEachIndexed { index, pair ->
                        FilterChip(
                            selected = selectedValueIndex == index,
                            onClick = { selectedValueIndex = index },
                            label = { Text(pair.second) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("優先度")
                Row {
                    (1..3).forEach { p ->
                        AssistChip(
                            onClick = { priority = p },
                            label = { Text(p.toString()) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        title,
                        goals.getOrNull(selectedGoalIndex)?.first,
                        values.getOrNull(selectedValueIndex)?.first,
                        priority
                    )
                },
                enabled = title.isNotBlank()
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } }
    )
}

@Composable
private fun WeeklyGoalTaskLinkDialog(
    weeklyGoal: WeeklyGoalEntity,
    candidates: List<TaskEntity>,
    selectedTaskIds: Set<Long>,
    onDismiss: () -> Unit,
    onConfirm: (List<Long>) -> Unit,
) {
    var selected by remember(weeklyGoal.id, selectedTaskIds) { mutableStateOf(selectedTaskIds) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("タスク紐づけ: ${weeklyGoal.title}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (candidates.isEmpty()) {
                    Text("紐づけ可能なタスクがありません。")
                } else {
                    candidates.forEach { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (task.id in selected) selected - task.id else selected + task.id
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = task.id in selected,
                                onCheckedChange = {
                                    selected = if (task.id in selected) selected - task.id else selected + task.id
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(task.title)
                                val due = task.dueDate?.let { millis ->
                                    val cal = Calendar.getInstance().apply { timeInMillis = millis }
                                    "%04d-%02d-%02d".format(
                                        cal.get(Calendar.YEAR),
                                        cal.get(Calendar.MONTH) + 1,
                                        cal.get(Calendar.DAY_OF_MONTH),
                                    )
                                } ?: "未設定"
                                Text("期日: $due", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Divider()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selected.toList()) }) { Text("保存") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { selected = emptySet() }) { Text("全解除") }
                TextButton(onClick = onDismiss) { Text("キャンセル") }
            }
        }
    )
}

private fun weekStartMillis(context: Context): Long {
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
