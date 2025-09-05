@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import java.util.Calendar
import com.motarikegi.goalswipe.data.entity.WeeklyThemeEntity

@Composable
fun WeeklyBoardScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val roles by viewModel.roles.collectAsState(initial = emptyList())
    val weekStart = remember { weekStartMillis() }
    val goals by viewModel.weeklyGoals(weekStart).collectAsState(initial = emptyList())
    val values by viewModel.repositoryValues().collectAsState(initial = emptyList())
    // 指針（テーマ）
    val guideline = viewModel.weeklyGuideline(weekStart).collectAsState(initial = null)
    val themesState = if (guideline.value != null) {
        viewModel.weeklyThemes(guideline.value!!.id).collectAsState(initial = emptyList())
    } else {
        mutableStateOf(emptyList())
    }
    val themes = themesState.value
    var showThemeEditor by remember { mutableStateOf(false) }
    var showDiff by remember { mutableStateOf(false) }

    LaunchedEffect(weekStart) { viewModel.ensureWeeklyGuideline(weekStart) }

    var editingRoleId by remember { mutableStateOf<Long?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("今週の指針", color = Color.Black) },
                navigationIcon = {
                    if (onBack != null) { androidx.compose.material3.TextButton(onClick = onBack) { Text("戻る", color = Color.Black) } }
                }
            )
        },
        floatingActionButton = {}
    ) { padding ->
        LazyColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { viewModel.allocateFromGuideline(weekStart) }, modifier = Modifier.padding(end = 8.dp)) { Text("指針から配分") }
                    Button(onClick = { viewModel.summarizeFromCompass(weekStart) }, modifier = Modifier.padding(end = 8.dp)) { Text("コンパスから要約") }
                    OutlinedButton(onClick = { showDiff = true }) { Text("差分調整") }
                }
            }
            item { Text("今週の指針（テーマ）", style = MaterialTheme.typography.titleMedium, color = Color.Black, modifier = Modifier.padding(8.dp)) }
            items(themes, key = { it.id }) { t ->
                ListItem(
                    headlineContent = { Text(t.title, color = Color.Black) },
                    supportingContent = {
                        Text("優先度: ${t.priority}  タグ: ${t.tagsCsv ?: "なし"}", color = Color.DarkGray)
                    },
                )
                Divider()
            }
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    OutlinedButton(onClick = { showThemeEditor = true }) { Text("テーマを追加") }
                }
            }
            items(roles, key = { it.id }) { role ->
                val itemsForRole = goals.filter { it.roleId == role.id }
                ListItem(
                    headlineContent = { Text(role.name, color = Color.Black) },
                    supportingContent = {
                        Column { itemsForRole.take(3).forEach { g -> Text("・${g.title}", color = Color.DarkGray) } }
                    },
                    trailingContent = { TextButton(onClick = { editingRoleId = role.id; showEditor = true }) { Text("追加/編集") } }
                )
                Divider()
            }
        }
    }

    if (showEditor && editingRoleId != null) {
        WeeklyGoalEditorDialog(
            roleId = editingRoleId!!,
            values = values.map { it.id to it.name },
            onDismiss = { showEditor = false },
            onConfirm = { title, valueId, priority ->
                if (title.isNotBlank()) {
                    viewModel.upsertWeeklyGoal(weekStart, editingRoleId!!, valueId, title.trim(), null, priority, "open")
                }
                showEditor = false
            }
        )
    }

    if (onBack != null) {
        BackHandler { onBack() }
    }

    if (showThemeEditor) {
        ThemeEditorDialog(
            onDismiss = { showThemeEditor = false },
            onConfirm = { title, priority, tags, notes ->
                val g = guideline.value
                if (g != null && title.isNotBlank()) {
                    viewModel.upsertWeeklyTheme(g.id, title.trim(), priority, tags.ifBlank { null }, notes.ifBlank { null })
                }
                showThemeEditor = false
            }
        )
    }

    if (showDiff) {
        val compass = viewModel.compass(weekStart).collectAsState(initial = emptyList()).value
        val themeCount = themes.size
        val compassCount = compass.size
        AlertDialog(
            onDismissRequest = { showDiff = false },
            title = { Text("差分の確認") },
            text = {
                Column {
                    Text("テーマ数: $themeCount")
                    Text("ロール最優先数: $compassCount")
                    Spacer(Modifier.height(6.dp))
                    Text("双方を更新した場合は、上の2ボタンで同期し、細部は手動で調整してください。")
                }
            },
            confirmButton = { TextButton(onClick = { showDiff = false }) { Text("閉じる") } }
        )
    }
}

@Composable
private fun ThemeEditorDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int, String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(1) }
    var tags by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("テーマを追加") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TextField(value = title, onValueChange = { title = it }, label = { Text("タイトル") })
                Spacer(Modifier.height(8.dp))
                Text("優先度")
                Row { (1..3).forEach { p -> AssistChip(onClick = { priority = p }, label = { Text(p.toString()) }, modifier = Modifier.padding(end = 6.dp), enabled = true) } }
                Spacer(Modifier.height(8.dp))
                TextField(value = tags, onValueChange = { tags = it }, label = { Text("タグ（カンマ区切り）") })
                Spacer(Modifier.height(8.dp))
                TextField(value = notes, onValueChange = { notes = it }, label = { Text("メモ(任意)") })
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(title, priority, tags, notes) }, enabled = title.isNotBlank()) { Text("保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } }
    )
}

@Composable
private fun WeeklyGoalEditorDialog(
    roleId: Long,
    values: List<Pair<Long, String>>,
    onDismiss: () -> Unit,
    onConfirm: (String, Long?, Int) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var selectedValueIndex by remember { mutableStateOf(-1) }
    var priority by remember { mutableStateOf(1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("重点目標を追加") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TextField(value = title, onValueChange = { title = it }, label = { Text("タイトル") })
                Spacer(Modifier.height(8.dp))
                Text("価値観（任意）")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    values.take(5).forEachIndexed { index, pair ->
                        FilterChip(selected = selectedValueIndex == index, onClick = { selectedValueIndex = index }, label = { Text(pair.second) }, modifier = Modifier.padding(end = 6.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("優先度")
                Row { (1..3).forEach { p -> AssistChip(onClick = { priority = p }, label = { Text(p.toString()) }, leadingIcon = {}, modifier = Modifier.padding(end = 6.dp), enabled = true, colors = if (priority == p) AssistChipDefaults.assistChipColors(labelColor = Color.Black) else AssistChipDefaults.assistChipColors()) } }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(title, values.getOrNull(selectedValueIndex)?.first, priority) }, enabled = title.isNotBlank()) { Text("保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } }
    )
}

private fun weekStartMillis(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val dow = cal.get(Calendar.DAY_OF_WEEK)
    val offset = when (dow) { Calendar.SUNDAY -> 6 else -> dow - Calendar.MONDAY }
    cal.add(Calendar.DAY_OF_MONTH, -offset)
    return cal.timeInMillis
}
