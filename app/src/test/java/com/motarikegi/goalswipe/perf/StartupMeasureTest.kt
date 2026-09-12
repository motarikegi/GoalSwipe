package com.motarikegi.goalswipe.perf

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.motarikegi.goalswipe.analytics.KpiMetrics
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * 簡易Startup測定（Robolectric利用可）。実アプリではreportFullyDrawnを呼ぶまでの時間を計測。
 */
@RunWith(RobolectricTestRunner::class)
class StartupMeasureTest {
    @Test
    fun startup_smoke() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        requireNotNull(app)
        val t0 = System.nanoTime()
        // 擬似: Application#onCreateでmarkAppStart、最初のCompose表示時にmarkFirstFrameを呼ぶ前提
        KpiMetrics.markAppStart()
        Thread.sleep(30) // 起動処理の代替
        KpiMetrics.markFirstFrame()
        val t = (System.nanoTime() - t0) / 1_000_000
        println("startup_end_to_end_ms=$t")
    }
}
