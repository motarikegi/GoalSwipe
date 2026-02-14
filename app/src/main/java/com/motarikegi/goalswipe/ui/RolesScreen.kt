@file:OptIn(ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.motarikegi.goalswipe.data.entity.RoleEntity
import com.motarikegi.goalswipe.data.entity.ValueEntity
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel

@Composable
fun RolesScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onNavigateValues: (() -> Unit)? = null,
) {
    val roles by viewModel.roles.collectAsState(initial = emptyList())
    val values by viewModel.repositoryValues().collectAsState(initial = emptyList())
    val roleValueLinks by viewModel.roleValueLinks().collectAsState(initial = emptyList())
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<RoleEntity?>(null) }
    var roleForValues by remember { mutableStateOf<RoleEntity?>(null) }
    val valueNameById = remember(values) { values.associate { it.id to it.name } }
    val valueIdsByRole = remember(roleValueLinks) {
        roleValueLinks.groupBy { it.roleId }
            .mapValues { (_, items) -> items.map { it.valueId }.toSet() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("役割マスター") },
                navigationIcon = {
                    if (onBack != null) { TextButton(onClick = onBack) { Text("戻る") } }
                },
                actions = {
                    if (onNavigateValues != null) {
                        TextButton(onClick = onNavigateValues) { Text("原理原則・価値観") }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { editing = null; showEditor = true }) { Text("＋役割") }
        }
    ) { padding ->
        LazyColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            items(roles, key = { it.id }) { role ->
                RoleRow(
                    role = role,
                    linkedValueNames = valueIdsByRole[role.id].orEmpty().mapNotNull { valueNameById[it] },
                    onEdit = { editing = role; showEditor = true },
                    onEditValues = { roleForValues = role },
                    onArchive = { viewModel.archiveRole(role.id, !role.archived) },
                    onMoveUp = { viewModel.reorderRole(role.id, (role.order - 1).coerceAtLeast(0)) },
                    onMoveDown = { viewModel.reorderRole(role.id, role.order + 1) }
                )
                Divider()
            }
        }
    }

    if (showEditor) {
        RoleEditorDialog(
            initial = editing,
            existingNames = roles.map { it.name },
            onDismiss = { showEditor = false },
            onConfirm = { name, category, color, icon ->
                if (name.isNotBlank()) {
                    val base = editing
                    val entity = if (base == null) {
                        RoleEntity(name = name.trim(), category = category, color = color, icon = icon, order = roles.size)
                    } else {
                        base.copy(name = name.trim(), category = category, color = color, icon = icon, updatedAt = System.currentTimeMillis())
                    }
                    viewModel.upsertRole(entity)
                }
                showEditor = false
            }
        )
    }
    val linkingTarget = roleForValues
    if (linkingTarget != null) {
        RoleValueLinkDialog(
            role = linkingTarget,
            values = values,
            selectedIds = valueIdsByRole[linkingTarget.id].orEmpty(),
            onDismiss = { roleForValues = null },
            onConfirm = { selected ->
                viewModel.setRoleValues(linkingTarget.id, selected)
                roleForValues = null
            }
        )
    }
    if (onBack != null) {
        BackHandler { onBack() }
    }
}

@Composable
private fun RoleRow(
    role: RoleEntity,
    linkedValueNames: List<String>,
    onEdit: () -> Unit,
    onEditValues: () -> Unit,
    onArchive: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val linkedText = if (linkedValueNames.isEmpty()) "未設定" else linkedValueNames.joinToString(" / ")
    ListItem(
        headlineContent = { Text(role.name) },
        supportingContent = {
            Column {
                Text("カテゴリ: ${role.category}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("価値観: $linkedText", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onEditValues, modifier = Modifier.padding(top = 4.dp)) {
                    Text("価値観を紐づけ")
                }
            }
        },
        leadingContent = {
            Box(modifier = Modifier.size(16.dp, 40.dp).background(Color(role.color ?: 0xFF607D8B.toInt())))
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onMoveUp) { Text("↑") }
                TextButton(onClick = onMoveDown) { Text("↓") }
                TextButton(onClick = onEdit) { Text("編集") }
                TextButton(onClick = onArchive) { Text(if (role.archived) "復元" else "アーカイブ") }
            }
        },
        modifier = Modifier.clickable { onEdit() }
    )
}

@Composable
private fun RoleEditorDialog(
    initial: RoleEntity?,
    existingNames: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int?, String?) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "自分") }
    var color by remember { mutableStateOf<Int?>(initial?.color) }
    var icon by remember { mutableStateOf(initial?.icon) }

    val duplicate by remember(name, initial, existingNames) {
        mutableStateOf(
            name.isNotBlank() && existingNames.any { it.equals(name.trim(), ignoreCase = true) && it != initial?.name }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "役割を追加" else "役割を編集") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    isError = duplicate,
                    supportingText = { if (duplicate) Text("同名の役割が存在します") }
                )
                Spacer(Modifier.height(8.dp))
                Text("カテゴリ")
                Row {
                    listOf("仕事", "家庭", "地域", "自分").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) }, modifier = Modifier.padding(end = 6.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("色（サンプル）")
                Row {
                    val palette = listOf(0xFFE57373, 0xFF64B5F6, 0xFF81C784, 0xFFFFB74D, 0xFFBA68C8)
                    palette.forEach { c ->
                        Box(modifier = Modifier.size(32.dp).background(Color(c.toInt())).clickable { color = c.toInt() })
                        Spacer(Modifier.width(8.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextField(value = icon.orEmpty(), onValueChange = { icon = it }, label = { Text("アイコン名(任意)") })
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(name, category, color, icon) }, enabled = name.isNotBlank() && !duplicate) { Text("保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } }
    )
}

@Composable
private fun RoleValueLinkDialog(
    role: RoleEntity,
    values: List<ValueEntity>,
    selectedIds: Set<Long>,
    onDismiss: () -> Unit,
    onConfirm: (List<Long>) -> Unit,
) {
    var selected by remember(role.id, selectedIds) { mutableStateOf(selectedIds) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${role.name} に紐づく価値観") },
        text = {
            if (values.isEmpty()) {
                Text("先に「原理原則・価値観」を追加してください。")
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    values.forEach { value ->
                        val checked = value.id in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (checked) selected - value.id else selected + value.id
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selected = if (isChecked) selected + value.id else selected - value.id
                                }
                            )
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(value.name)
                                val principle = value.principle?.trim().orEmpty()
                                if (principle.isNotBlank()) {
                                    Text(
                                        principle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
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
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } }
    )
}

