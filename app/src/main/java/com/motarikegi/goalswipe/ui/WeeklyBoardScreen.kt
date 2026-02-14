@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui
import com.motarikegi.goalswipe.R

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import java.util.Calendar
import com.motarikegi.goalswipe.data.pref.UserPrefs
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.motarikegi.goalswipe.data.entity.WeeklyThemeEntity
import com.motarikegi.goalswipe.data.entity.CompassItemEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WeeklyBoardScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val roles by viewModel.roles.collectAsState(initial = emptyList())
    val context = LocalContext.current
    val weekStart = remember { weekStartMillis(context) }
    val goals by viewModel.weeklyGoals(weekStart).collectAsState(initial = emptyList())
    val values by viewModel.repositoryValues().collectAsState(initial = emptyList())
    val compass by viewModel.compass(weekStart).collectAsState(initial = emptyList())
    // 指針（テーマ）
    val guideline = viewModel.weeklyGuideline(weekStart).collectAsState(initial = null)
    val themesState = if (guideline.value != null) {
        viewModel.weeklyThemes(guideline.value!!.id).collectAsState(initial = emptyList())
    } else {
        remember { mutableStateOf(emptyList<WeeklyThemeEntity>()) }
    }
    val themes = themesState.value
    var showThemeEditor by remember { mutableStateOf(false) }
    var editingTheme by remember { mutableStateOf<WeeklyThemeEntity?>(null) }
    var deletingTheme by remember { mutableStateOf<WeeklyThemeEntity?>(null) }
    var showDiff by remember { mutableStateOf(false) }
    var showAddFromTheme by remember { mutableStateOf(false) }
    var selectedThemeIndex by remember { mutableStateOf(0) }
    var selectedRoleIndex by remember { mutableStateOf(0) }
    var compassGoalText by remember { mutableStateOf("") }
    var showAllocateHelp by remember { mutableStateOf(false) }
    var deletingCompass by remember { mutableStateOf<CompassItemEntity?>(null) }
    val scope = rememberCoroutineScope()
    var summarizeBusy by remember { mutableStateOf(false) }
    var allocateBusy by remember { mutableStateOf(false) }

    LaunchedEffect(weekStart) { viewModel.ensureWeeklyGuideline(weekStart) }

    var editingRoleId by remember { mutableStateOf<Long?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.weekly_board_title)) },
                navigationIcon = {
                    if (onBack != null) { androidx.compose.material3.TextButton(onClick = onBack) { Text(stringResource(id = R.string.common_back)) } }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (themes.isNotEmpty() && roles.isNotEmpty()) {
                        selectedThemeIndex = 0
                        selectedRoleIndex = 0
                        compassGoalText = themes.first().title
                        showAddFromTheme = true
                    }
                },
                modifier = Modifier.testTag("fab_add_to_compass")
            ) { Text(stringResource(id = com.motarikegi.goalswipe.R.string.add_to_compass)) }
        }
    ) { padding ->
        LazyColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { viewModel.allocateFromGuideline(weekStart) }, modifier = Modifier.padding(end = 8.dp)) { Text("指針から配分") }
                    
                    OutlinedButton(onClick = { showDiff = true }) { Text("差分調整") }
                }
            }
            item { Text("今週の指針（テーマ）", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(8.dp)) }
            items(themes, key = { "theme-" + it.id }) { t ->
                ListItem(
                    headlineContent = { Text(t.title) },
                    supportingContent = {
                        Text("優先度: ${t.priority}  タグ: ${t.tagsCsv ?: "なし"}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                )
                Divider()
            }
            // テーマ管理（簡易）
            item {
                if (themes.isNotEmpty()) {
                    var idx by remember { mutableStateOf(0) }
                    val safeIdx = idx.coerceIn(0, themes.lastIndex)
                    val currentTheme = themes[safeIdx]
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "編集対象: ${currentTheme.title}", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { editingTheme = currentTheme }, modifier = Modifier.padding(end = 8.dp)) { Text("編集") }
                        OutlinedButton(onClick = { deletingTheme = currentTheme }, modifier = Modifier.padding(end = 8.dp)) { Text("削除") }
                        OutlinedButton(onClick = { if (themes.isNotEmpty()) idx = (safeIdx + 1) % themes.size }) { Text("次へ") }
                    }
                }
            }

            // Integrated compass list
            if (themes.isEmpty()) {
                item {
                    Card(modifier = Modifier.padding(8.dp)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("No themes yet. Create one to plan the week.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { showThemeEditor = true }) { Text("Add Theme") }
                        }
                    }
                }
            }
            item { Text("ロール最優先", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(8.dp)) }
            items(compass, key = { "compass-" + it.id }) { c ->
                val roleName = roles.firstOrNull { it.id == c.roleId }?.name ?: "Role"
                ListItem(
                    headlineContent = { Text(c.goal, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                    supportingContent = { Text(roleName, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                )
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Spacer(Modifier.width(0.dp))
                    Spacer(Modifier.width(8.dp))
                    Spacer(Modifier.width(0.dp))
                }
                Divider()
            }
            if (compass.isEmpty()) {
                item {
                    Card(modifier = Modifier.padding(8.dp)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("未設定です。週テーマから追加してください。", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = {
                                if (themes.isNotEmpty() && roles.isNotEmpty()) {
                                    selectedThemeIndex = 0
                                    selectedRoleIndex = 0
                                    compassGoalText = themes.first().title
                                    showAddFromTheme = true
                                }
                            }, enabled = themes.isNotEmpty() && roles.isNotEmpty()) { Text("テーマから追加") }
                        }
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    OutlinedButton(onClick = { showThemeEditor = true }) { Text("テーマを追加") }
                }
            }
            items(roles, key = { "role-" + it.id }) { role ->
                val itemsForRole = goals.filter { it.roleId == role.id }
                ListItem(
                    headlineContent = { Text(role.name) },
                    supportingContent = {
                        Column { itemsForRole.take(3).forEach { g -> Text("・${g.title}", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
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
                if (title.isNotBlank()) {
                    viewModel.addWeeklyTheme(weekStart, title.trim(), priority, tags.ifBlank { null }, notes.ifBlank { null })
                }
                showThemeEditor = false
            }
        )
    }

    if (editingTheme != null) {
        ThemeEditDialog(
            theme = editingTheme!!,
            onDismiss = { editingTheme = null },
            onConfirm = { updated ->
                viewModel.updateWeeklyTheme(updated)
                editingTheme = null
            }
        )
    }

    if (deletingTheme != null) {
        AlertDialog(
            onDismissRequest = { deletingTheme = null },
            title = { Text("テーマを削除しますか？") },
            text = { Text("この操作は取り消せません。") },
            confirmButton = { TextButton(onClick = { viewModel.deleteWeeklyTheme(deletingTheme!!); deletingTheme = null }) { Text("削除") } },
            dismissButton = { TextButton(onClick = { deletingTheme = null }) { Text("キャンセル") } }
        )
    }

    if (showAddFromTheme) {
        val themeTitles = themes.map { it.title }
        val roleNames = roles.map { it.name }
        AlertDialog(
            onDismissRequest = { showAddFromTheme = false },
            title = { Text("週テーマから追加") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(text = "Theme:")
                    Text(text = themeTitles.getOrNull(selectedThemeIndex) ?: "-", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Text(text = "Role:")
                    Text(text = roleNames.getOrNull(selectedRoleIndex) ?: "-", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    TextField(value = compassGoalText, onValueChange = { compassGoalText = it }, label = { Text("Goal") })
                    Spacer(Modifier.height(8.dp))
                    Row {
                        OutlinedButton(onClick = { if (themes.isNotEmpty()) { selectedThemeIndex = (selectedThemeIndex + 1) % themes.size; compassGoalText = themes[selectedThemeIndex].title } }, modifier = Modifier.padding(end = 8.dp)) { Text("Next Theme") }
                        OutlinedButton(onClick = { if (roles.isNotEmpty()) { selectedRoleIndex = (selectedRoleIndex + 1) % roles.size } }) { Text("Next Role") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val theme = themes.getOrNull(selectedThemeIndex)
                    val role = roles.getOrNull(selectedRoleIndex)
                    if (theme != null && role != null && compassGoalText.isNotBlank()) {
                        viewModel.upsertCompassItem(weekStart, role.id, compassGoalText.trim(), theme.tagsCsv, priority = 1)
                    }
                    showAddFromTheme = false
                }, enabled = themes.isNotEmpty() && roles.isNotEmpty() && compassGoalText.isNotBlank(), modifier = Modifier.testTag("btn_confirm_add_to_compass")) {
                    Text(stringResource(id = com.motarikegi.goalswipe.R.string.confirm_add))
                }
            },
            dismissButton = { TextButton(onClick = { showAddFromTheme = false }) { Text("Cancel") } }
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
                Row {
                    (1..3).forEach { p ->
                        AssistChip(
                            onClick = { priority = p },
                            label = { Text(p.toString()) },
                            modifier = Modifier.padding(end = 6.dp),
                            enabled = true,
                            colors = if (priority == p) {
                                AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            } else {
                                AssistChipDefaults.assistChipColors()
                            }
                        )
                    }
                }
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
                Row {
                    (1..3).forEach { p ->
                        AssistChip(
                            onClick = { priority = p },
                            label = { Text(p.toString()) },
                            modifier = Modifier.padding(end = 6.dp),
                            enabled = true,
                            colors = if (priority == p) {
                                AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            } else {
                                AssistChipDefaults.assistChipColors()
                            }
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(title, values.getOrNull(selectedValueIndex)?.first, priority) }, enabled = title.isNotBlank()) { Text("保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } }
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

@Composable
private fun ThemeEditDialog(
    theme: WeeklyThemeEntity,
    onDismiss: () -> Unit,
    onConfirm: (WeeklyThemeEntity) -> Unit,
) {
    var title by remember { mutableStateOf(theme.title) }
    var priority by remember { mutableStateOf(theme.priority) }
    var tags by remember { mutableStateOf(theme.tagsCsv ?: "") }
    var notes by remember { mutableStateOf(theme.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("テーマを編集") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TextField(value = title, onValueChange = { title = it }, label = { Text("タイトル") })
                Spacer(Modifier.height(8.dp))
                Text("優先度")
                Row {
                    (1..3).forEach { p ->
                        AssistChip(
                            onClick = { priority = p },
                            label = { Text(p.toString()) },
                            modifier = Modifier.padding(end = 6.dp),
                            enabled = true,
                            colors = if (priority == p) {
                                AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            } else {
                                AssistChipDefaults.assistChipColors()
                            }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextField(value = tags, onValueChange = { tags = it }, label = { Text("タグ（カンマ区切り）") })
                Spacer(Modifier.height(8.dp))
                TextField(value = notes, onValueChange = { notes = it }, label = { Text("メモ(任意)") })
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        theme.copy(
                            title = title.trim(),
                            priority = priority,
                            tagsCsv = tags.ifBlank { null },
                            notes = notes.ifBlank { null },
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                },
                enabled = title.isNotBlank()
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } }
    )
}




















