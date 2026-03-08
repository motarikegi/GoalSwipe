package com.motarikegi.goalswipe.mvp.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.motarikegi.goalswipe.analytics.Analytics

@Composable
fun OnboardingFlow(
    modifier: Modifier = Modifier,
    vm: OnboardingViewModel = viewModel()
) {
    val ui by vm.ui.collectAsState()
    val ctx = LocalContext.current
    Column(modifier.fillMaxSize().padding(16.dp)) {
        StepHeader(step = ui.step)
        Spacer(Modifier.height(12.dp))
        when (ui.step) {
            0 -> StepValues(onHelp = vm::openHelp)
            1 -> StepRoles(onHelp = vm::openHelp)
            2 -> StepWeeklyGuideline(onHelp = vm::openHelp)
            else -> StepDaily(onHelp = vm::openHelp)
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = vm::prev, enabled = ui.step > 0) { Text("戻る") }
            Row {
                OutlinedButton(onClick = { vm.resetAndShowAgain(); Analytics.track(Analytics.Event.OnboardingExit, mapOf("step" to ui.step)) }) { Text("リセット") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = vm::next) { Text(if (ui.step >= 3) "完了" else "次へ") }
            }
        }
    }
    if (ui.helpOpen) HelpDialog(onDismiss = vm::closeHelp)
    LaunchedEffect(ui.step) {
        Analytics.track(Analytics.Event.OnboardingStepView, mapOf("step" to ui.step))
        OnboardingPrefs.setStepSeen(ctx, "${ui.step}", true)
    }
}

@Composable private fun StepHeader(step: Int) {
    val titles = listOf("大事にしたいこと", "生活領域", "今週のフォーカス", "日次タスク")
    Text("オンボーディング", style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(6.dp))
    AssistChip(onClick = {}, label = { Text("${step+1}/4 ${titles[step.coerceIn(0,3)]}") })
}

@Composable private fun HelpDialog(onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text("ヒント") },
        text = { Column { Text("・大事にしたいこと→生活領域→今週のフォーカス→日次の順に設定") ; Text("・生活領域フォーカスを日次へ配分→実施時間") } },
        confirmButton = { TextButton(onClick = onDismiss) { Text("閉じる") } }
    )
}

@Composable private fun ContextHelpChip(text: String, onClick: () -> Unit) {
    AssistChip(onClick = onClick, label = { Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis) })
}

@Composable private fun StepValues(onHelp: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("大事にしたいこと", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = true, onClick = {}, label = { Text("成長") })
                FilterChip(selected = true, onClick = {}, label = { Text("家族") })
                FilterChip(selected = false, onClick = {}, label = { Text("健康") })
            }
            Spacer(Modifier.height(8.dp))
            ContextHelpChip("大事にしたいことの選び方", onHelp)
        }
    }
}

@Composable private fun StepRoles(onHelp: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("生活領域", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = true, onClick = {}, label = { Text("開発") })
                FilterChip(selected = true, onClick = {}, label = { Text("家族") })
                FilterChip(selected = false, onClick = {}, label = { Text("学習") })
            }
            Spacer(Modifier.height(8.dp))
            ContextHelpChip("生活領域フォーカスの決め方", onHelp)
        }
    }
}

@Composable private fun StepWeeklyGuideline(onHelp: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("今週のフォーカス", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text("深い作業を1日2時間 / 家族時間の質向上 / 毎日30分の運動", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            ContextHelpChip("フォーカスの作り方", onHelp)
        }
    }
}

@Composable private fun StepDaily(onHelp: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("日次タスク", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text("今日の予定に落とし込み、実施時間で守る", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            ContextHelpChip("実施時間のコツ", onHelp)
        }
    }
}

@Preview(showBackground = true)
@Composable private fun PreviewOnboardingFlow() { OnboardingFlow() }

