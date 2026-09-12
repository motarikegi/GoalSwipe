@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.data.TaskRepository
import com.motarikegi.goalswipe.data.pref.UserPrefs
import com.motarikegi.goalswipe.ui.gantt.GanttChartCard
import com.motarikegi.goalswipe.ui.gantt.GanttTaskInput
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel
import java.util.Calendar

@Composable
fun QuadrantHomeScreen(
    viewModel: TaskViewModel,
    onOpenQuadrant: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val q1 by viewModel.q1Card.collectAsState(initial = TaskRepository.QuadrantCardData(0, 0, null))
    val q2 by viewModel.q2Card.collectAsState(initial = TaskRepository.QuadrantCardData(0, 0, null))
    val q3 by viewModel.q3Card.collectAsState(initial = TaskRepository.QuadrantCardData(0, 0, null))
    val q4 by viewModel.q4Card.collectAsState(initial = TaskRepository.QuadrantCardData(0, 0, null))

    val cards = listOf(
        QuadCard(1, "第Ⅰ（緊急×重要）", q1),
        QuadCard(2, "第Ⅱ（非緊急×重要）", q2),
        QuadCard(3, "第Ⅲ（緊急×非重要）", q3),
        QuadCard(4, "第Ⅳ（非緊急×非重要）", q4),
    )

    val context = LocalContext.current
    val roles by viewModel.roles.collectAsState(initial = emptyList())
    val weekStart = remember(context) { weekStartMillis(context) }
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
    val allTasks by viewModel.pendingTasks.collectAsState(initial = emptyList())
    val compass by viewModel.compass(weekStart).collectAsState(initial = emptyList())
    val roleNameById = remember(roles) { roles.associate { it.id to it.name } }
    val weeklyGoalById = remember(weeklyGoals) { weeklyGoals.associateBy { it.id } }
    val weekEndExclusive = remember(weekStart) { weekStart + 7L * 24L * 60L * 60L * 1000L }
    val weeklyGanttTasks = remember(allTasks) {
        allTasks.map { task ->
            GanttTaskInput(
                id = task.id,
                title = task.title,
                startAt = task.start ?: task.createdAt,
                endAt = task.dueDate ?: task.end ?: task.start ?: task.createdAt,
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("今週のマイルストーン", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    if (weeklyGoals.isEmpty()) {
                        Text("未設定", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        weeklyGoals.take(5).forEach { goal ->
                            val linkedMilestone = goal.goalId?.let { milestoneById[it]?.title }
                            Text(
                                "・${goal.title}${if (!linkedMilestone.isNullOrBlank()) "（$linkedMilestone）" else ""}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("役割別の最優先アクション", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    if (compass.isEmpty()) {
                        Text("未設定", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        compass.forEach { item ->
                            val roleName = roleNameById[item.roleId] ?: "Role"
                            val action = item.sourceWeeklyGoalId?.let { weeklyGoalById[it]?.title } ?: item.goal
                            ListItem(
                                headlineContent = { Text(roleName) },
                                supportingContent = { Text(action, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        }

        item {
            GanttChartCard(
                heading = "今週タスク（ガント表示）",
                tasks = weeklyGanttTasks,
                windowStart = weekStart,
                windowEndExclusive = weekEndExclusive,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Text("優先度マトリクス", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 4.dp))
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuadrantCard(
                    card = cards[0],
                    onClick = { onOpenQuadrant(cards[0].quadrant) },
                    modifier = Modifier.weight(1f)
                )
                QuadrantCard(
                    card = cards[1],
                    onClick = { onOpenQuadrant(cards[1].quadrant) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuadrantCard(
                    card = cards[2],
                    onClick = { onOpenQuadrant(cards[2].quadrant) },
                    modifier = Modifier.weight(1f)
                )
                QuadrantCard(
                    card = cards[3],
                    onClick = { onOpenQuadrant(cards[3].quadrant) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private data class QuadCard(val quadrant: Int, val title: String, val data: TaskRepository.QuadrantCardData)

@Composable
private fun QuadrantCard(card: QuadCard, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .height(150.dp)
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            Text(card.title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Row {
                AssistChip(onClick = {}, label = { Text("件数 ${card.data.count}") })
                Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            AssistChip(onClick = {}, label = { Text("合計 ${card.data.totalEstimate}分") })
            Spacer(Modifier.height(8.dp))
            val topTitle = card.data.top?.title
            if (!topTitle.isNullOrBlank()) {
                Text(
                    "最上位: $topTitle",
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text("最上位: -", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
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

