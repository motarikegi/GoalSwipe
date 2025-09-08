package com.motarikegi.goalswipe.analytics

import android.os.SystemClock
import com.motarikegi.goalswipe.perf.traceSection
import java.util.UUID
import kotlin.system.measureNanoTime

/**
 * KPI計測: 起動時間/象限切替/週ダッシュ描画/DBクエリ/クラッシュ率/第Ⅱ領域比率/週次継続率
 * 送信先はAnalytics.trackでログへ。実運用ではバッファ→バッチ送信。
 */
object KpiMetrics {
    // 起動: t0 -> firstFrame / reportFullyDrawn
    private var appStartUptime: Long = 0L
    private var appFirstFrameUptime: Long = 0L
    fun markAppStart() { appStartUptime = SystemClock.uptimeMillis() }
    fun markFirstFrame() {
        appFirstFrameUptime = SystemClock.uptimeMillis()
        if (appStartUptime > 0) Analytics.track(
            Analytics.Event.OnboardingStepView, // 再利用: 実運用は専用Event
            mapOf("kpi" to "startup_ms", "v" to (appFirstFrameUptime - appStartUptime))
        )
    }

    // 象限切替: UI側で呼び出す
    inline fun <T> measureQuadrantSwitch(block: () -> T): T {
        var r: T
        val ns = measureNanoTime { r = traceSection("ui/quadrant/switch", block) }
        Analytics.track(Analytics.Event.OnboardingStepView, mapOf("kpi" to "quad_switch_ms", "v" to ns / 1_000_000))
        return r
    }

    // 週ダッシュ描画（compose内でまとめて）
    inline fun <T> measureWeeklyDash(block: () -> T): T {
        var r: T
        val ns = measureNanoTime { r = traceSection("ui/weekly/dash_compose", block) }
        Analytics.track(Analytics.Event.OnboardingStepView, mapOf("kpi" to "weekly_dash_ms", "v" to ns / 1_000_000))
        return r
    }

    // DBクエリ計測ラッパ
    inline fun <T> measureDb(name: String, block: () -> T): T {
        var r: T
        val ns = measureNanoTime { r = traceSection("db/$name", block) }
        Analytics.track(Analytics.Event.OnboardingStepView, mapOf("kpi" to "db_ms", "name" to name, "v" to ns / 1_000_000))
        return r
    }

    // クラッシュ率: setDefaultUncaughtExceptionHandler で捕捉し計上（起動時に呼ぶ）
    fun installCrashHook() {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            Analytics.track(Analytics.Event.OnboardingExit, mapOf("kpi" to "crash", "msg" to (e.message ?: "")))
            prev?.uncaughtException(t, e)
        }
    }

    // 第Ⅱ領域比率: 0..1 を定期ログ（週頭・日末）
    fun logQ2Ratio(ratio: Double) {
        Analytics.track(Analytics.Event.OnboardingStepComplete, mapOf("kpi" to "q2_ratio", "v" to ratio))
    }

    // 週次継続率: 前週アクティブのうち今週もアクティブ (0..1)
    fun logWeeklyRetention(ratio: Double) {
        Analytics.track(Analytics.Event.OnboardingStepComplete, mapOf("kpi" to "weekly_retention", "v" to ratio))
    }
}

