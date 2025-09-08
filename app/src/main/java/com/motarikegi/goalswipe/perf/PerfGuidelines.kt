package com.motarikegi.goalswipe.perf

import androidx.tracing.Trace

/**
 * 計測ポイント(Tracing/Benchmark)と最適化タスク メモ
 *
 * 計測(Tracing)
 * - Repository:
 *   - "repo/load_daily" … Task取得Flow発行前後
 *   - "repo/load_weekly" … Compass/Guideline同時取得
 *   - "repo/allocate_from_guideline" / "repo/summarize_to_guideline"
 * - UI(Compose):
 *   - "ui/qdash/compose" … 象限カード4枚のcompose
 *   - "ui/qdash/diff" … LazyColumn差分適用
 *   - "ui/weekly/pinned" … 指針カードcompose
 *   - "ui/daily/drag" … ドラッグ処理
 * - DB: EXPLAIN QUERY PLAN を定期実行し、欠落Index検出
 *
 * 最適化タスク
 * - 差分描画:
 *   - LazyColumn に key と contentType を付与
 *   - itemモデルを @Immutable / data class で equals 安定化
 *   - Derived/remember: expensiveな計算は remember/derivedStateOf
 * - Flow制御:
 *   - distinctUntilChanged() / distinctUntilChangedBy { list.hashCode() }
 *   - shareIn(viewModelScope, WhileSubscribed(5000), replay=1)
 *   - mapLatest/flowOn(Dispatchers.Default) で合成・分類をワーカースレッドへ
 * - DBインデックス:
 *   - tasks(status, urgency, importance), tasks(due_date), tasks(role_id), tasks(goal_id)
 *   - compass_items(week_start, role_id, priority)
 *   - weekly_themes(guideline_id, priority), weekly_guidelines(week_start unique)
 *   - goals(mission_id), goals(target_date)
 * - スクロール:
 *   - rememberLazyListState + itemKey + contentType
 *   - Paging(将来) or chunked描画
 *   - 大量リストは simple layout のみ(重いmodifier回避)
 */

inline fun <T> traceSection(name: String, block: () -> T): T {
    Trace.beginSection(name)
    return try { block() } finally { Trace.endSection() }
}

