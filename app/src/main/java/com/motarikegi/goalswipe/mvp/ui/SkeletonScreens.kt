package com.motarikegi.goalswipe.mvp.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    CenterColumn(title = "オンボーディング", subtitle = "大事にしたいこと→生活領域→今週のフォーカスを設定") {
        Button(onClick = onDone) { Text("開始") }
    }
}

@Composable
fun DailySkeletonScreen(onGoWeekly: () -> Unit) {
    CenterColumn(title = "日次", subtitle = "タスク/ABC/象限ダッシュ") {
        Button(onClick = onGoWeekly) { Text("週画面へ") }
    }
}

@Composable
fun WeeklySkeletonScreen(onGoMonthly: () -> Unit) {
    CenterColumn(title = "週次", subtitle = "今週のフォーカス・生活領域フォーカス") {
        Button(onClick = onGoMonthly) { Text("月画面へ") }
    }
}

@Composable
fun MonthlySkeletonScreen(onGoDaily: () -> Unit) {
    CenterColumn(title = "月間", subtitle = "カレンダー + Master List + マイルストーン") {
        Button(onClick = onGoDaily) { Text("日画面へ") }
    }
}

@Composable
fun ValuesSkeletonScreen() {
    CenterColumn(title = "大事にしたいこと", subtitle = "価値観・生活領域の編集") {}
}

@Composable
private fun CenterColumn(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        content()
    }
}


