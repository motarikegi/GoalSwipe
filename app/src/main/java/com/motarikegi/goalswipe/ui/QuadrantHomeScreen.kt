@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.motarikegi.goalswipe.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.data.TaskRepository
import com.motarikegi.goalswipe.ui.viewmodel.TaskViewModel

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

    LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = modifier.fillMaxSize().padding(8.dp)) {
        items(cards, key = { it.quadrant }) { c ->
            QuadrantCard(c, onClick = { onOpenQuadrant(c.quadrant) })
        }
    }
}

private data class QuadCard(val quadrant: Int, val title: String, val data: TaskRepository.QuadrantCardData)

@Composable
private fun QuadrantCard(card: QuadCard, onClick: () -> Unit) {
    Card(modifier = Modifier
        .padding(6.dp)
        .fillMaxWidth()
        .height(140.dp)
        .clickable { onClick() }) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(card.title, style = MaterialTheme.typography.titleSmall, color = Color.Black)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssistChip(onClick = {}, label = { Text("件数 ${card.data.count}") })
                Spacer(Modifier.width(8.dp))
                AssistChip(onClick = {}, label = { Text("合計 ${card.data.totalEstimate}分") })
            }
            Spacer(Modifier.height(8.dp))
            val topTitle = card.data.top?.title
            if (!topTitle.isNullOrBlank()) {
                Text("最上位: $topTitle", maxLines = 2, overflow = TextOverflow.Ellipsis, color = Color.DarkGray)
            } else {
                Text("最上位: -", color = Color.DarkGray)
            }
            Spacer(Modifier.weight(1f))
            // 役割色バーは後続で実装（MVPでは簡略）
        }
    }
}

