@file:OptIn(ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.data.entity.ValueEntity
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel

@Composable
@Suppress("unused")
fun ValuesAndPrinciplesScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val values by viewModel.repositoryValues().collectAsState(initial = emptyList())
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ValueEntity?>(null) }
    var deleting by remember { mutableStateOf<ValueEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("原理原則・価値観") },
                navigationIcon = {
                    if (onBack != null) {
                        TextButton(onClick = onBack) { Text("戻る") }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { editing = null; showEditor = true }) {
                Text("＋追加")
            }
        }
    ) { padding ->
        Column(modifier = modifier.fillMaxSize().padding(padding)) {
            Text(
                "どうありたいか（原理原則）を、価値観として一体で管理します。",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            if (values.isEmpty()) {
                Text(
                    "未設定です。まずは1つ追加してください。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(values, key = { it.id }) { value ->
                        ListItem(
                            headlineContent = { Text(value.name) },
                            supportingContent = {
                                val principle = value.principle?.trim().orEmpty()
                                if (principle.isBlank()) {
                                    Text(
                                        "原理原則の説明は未設定",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        principle,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            trailingContent = {
                                Row {
                                    TextButton(onClick = { editing = value; showEditor = true }) { Text("編集") }
                                    TextButton(onClick = { deleting = value }) { Text("削除") }
                                }
                            }
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    if (showEditor) {
        ValueEditorDialog(
            initial = editing,
            existingNames = values.map { it.name },
            onDismiss = { showEditor = false },
            onConfirm = { name, principle ->
                val trimmedName = name.trim()
                val normalizedPrinciple = principle.trim().ifBlank { null }
                if (trimmedName.isNotBlank()) {
                    val base = editing
                    val entity = if (base == null) {
                        ValueEntity(
                            name = trimmedName,
                            principle = normalizedPrinciple,
                            order = values.size
                        )
                    } else {
                        base.copy(name = trimmedName, principle = normalizedPrinciple)
                    }
                    viewModel.upsertValue(entity)
                }
                showEditor = false
            }
        )
    }

    val target = deleting
    if (target != null) {
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("削除しますか？") },
            text = {
                Text("「${target.name}」を削除します。役割との紐づけにも反映されます。")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteValue(target)
                    deleting = null
                }) { Text("削除") }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("キャンセル") }
            }
        )
    }

    if (onBack != null) {
        BackHandler { onBack() }
    }
}

@Composable
private fun ValueEditorDialog(
    initial: ValueEntity?,
    existingNames: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var principle by remember { mutableStateOf(initial?.principle.orEmpty()) }

    val duplicate by remember(name, initial, existingNames) {
        mutableStateOf(
            name.isNotBlank() &&
                existingNames.any {
                    it.equals(name.trim(), ignoreCase = true) &&
                        !it.equals(initial?.name.orEmpty(), ignoreCase = true)
                }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "原理原則・価値観を追加" else "原理原則・価値観を編集") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    isError = duplicate,
                    supportingText = { if (duplicate) Text("同名の価値観が存在します") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = principle,
                    onValueChange = { principle = it },
                    label = { Text("どうありたいか（原理原則）") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "例: 誠実に、短期成果より長期の信頼を優先する。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, principle) },
                enabled = name.isNotBlank() && !duplicate
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } }
    )
}
