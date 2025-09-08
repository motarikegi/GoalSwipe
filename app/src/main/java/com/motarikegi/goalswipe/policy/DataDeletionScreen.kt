package com.motarikegi.goalswipe.policy

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.motarikegi.goalswipe.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun DataDeletionScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    Column(modifier.padding(16.dp)) {
        Text("データ削除の請求", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("ローカルの全データを削除できます。クラウド同期を利用している場合は、下のボタンからサポートに削除請求を送信してください。")
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            CoroutineScope(Dispatchers.IO).launch {
                AppDatabase.getInstance(ctx).clearAllTables()
            }
        }) { Text("ローカルデータを削除") }
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@example.com")).apply {
                putExtra(Intent.EXTRA_SUBJECT, "[削除請求] GoalSwipe")
                putExtra(Intent.EXTRA_TEXT, "ユーザー識別用ハッシュと削除対象の説明を記載してください。")
            }
            ctx.startActivity(mail)
        }) { Text("サポートに削除請求を送る") }
    }
}

