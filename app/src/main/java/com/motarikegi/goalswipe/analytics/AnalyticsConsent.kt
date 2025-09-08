package com.motarikegi.goalswipe.analytics

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

object AnalyticsPrefs {
    private const val PF = "analytics_prefs"
    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PF, Context.MODE_PRIVATE)
    fun isOptIn(ctx: Context): Boolean = prefs(ctx).getBoolean("opt_in", false)
    fun setOptIn(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean("opt_in", v).apply()
}

object AnalyticsGuard {
    fun trackIfAllowed(ctx: Context, event: Analytics.Event, props: Map<String, Any?> = emptyMap()) {
        if (AnalyticsPrefs.isOptIn(ctx)) Analytics.track(event, props)
    }
}

@Composable
fun AnalyticsConsentScreen(
    modifier: Modifier = Modifier,
    ctx: Context,
    onDone: () -> Unit
) {
    var optIn by remember { mutableStateOf(AnalyticsPrefs.isOptIn(ctx)) }
    Column(modifier.padding(16.dp)) {
        Text("分析のオプトイン", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("匿名化された利用状況（起動時間、描画時間、クラッシュ等）の送信に同意します。個人を特定するデータは含みません。")
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("同意する")
            Switch(checked = optIn, onCheckedChange = { optIn = it })
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick = { AnalyticsPrefs.setOptIn(ctx, optIn); onDone() }) { Text("保存") }
    }
}

