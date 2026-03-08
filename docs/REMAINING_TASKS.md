# Remaining Tasks (MVP – Weekly Guideline ⇄ Compass, Monthly/SMART)

## P1 – Weekly (This Sprint)
- Summarize (Compass → Guideline):
  - Replace placeholder with tags + TF‑IDF clustering to generate top 1–3 themes.
  - Add preview list with accept/reject per theme in diff modal.
- Allocate (Guideline → Compass):
  - Replace placeholder with scoring: past completion, value match, impact (priority/effort).
  - Show proposed role goals with inline edit before apply.
- Diff Modal (two‑way):
  - List changes on both sides (title/priority/status/tags). Allow adopt/reject per item.
  - Persist LWW + user overrides.
- Daily pin card
  - Add quick actions: jump to Weekly, refresh proposals.

## P2 – Daily Integration / UX
- Show role‑filtered “top focus” chip row from Compass.
- Add inline role switch + filter cache (<=100ms update).
- Stabilize swipe UI test (waitUntil/semantics target tuning).

## P3 – Monthly & SMART
- Data: Goal/Step/MonthlyPlan(+Xref)/WeeklyPlan(+Xref) – finalize schema and migrations.
- SMART Goal form (title/metric/behaviors/realistic/deadline/priority, optional why/value/role).
- Step breakdown UI → generate tasks (inherit deadline/priority with overrides).
- Monthly Board: Major Tasks + Master Task List (reorder/add/remove).
- Import from Monthly → Weekly (select & order).

## P4 – Search/Filter/Analytics
- Saved filters: role × period × priority × status × delegate.
- Role dashboard: time sum, A/B/C done rate, carry‑over chain, consecutive misses.
- Balance warning banner (configurable thresholds).

## P2.5 – Gantt Chart Improvements (Taskize)
- Timescale accuracy:
  - Replace fixed `Month=30 days` scale with calendar-aware bucketing (28/29/30/31 + week start setting).
  - Define timezone rule (device local as default) and verify day-boundary rounding at DST transitions.
- Readability / UX:
  - Add sticky date header and "today" vertical marker.
  - Add lane packing for overlapping tasks to avoid bar collisions.
  - Truncate long titles + tooltip/detail bottom sheet on tap.
- Interaction:
  - Tap bar to open task detail, long-press to edit date range.
  - Add quick filter chips (role / priority / status) shared with existing task filters.
  - Keep selected scale and horizontal scroll position per screen state.
- Data integrity:
  - Validate `startAt/endAt` on save (null/reverse/range) and auto-normalize with user-visible warning.
  - Clarify handling for open-ended tasks (`start only` / `end only`) in model and UI labels.
- Performance:
  - Virtualize long lists (LazyColumn + lightweight row content) to handle 500+ tasks.
  - Cache scaled bars by `(window, scale, task hash)` and add recomposition budget target (<16ms/frame).
- Accessibility / i18n:
  - Add semantics labels for bar start/end/span and screen-reader readable date ranges.
  - Ensure EN/JA labels for scale and date format policy are centralized in string resources.
- Quality gate:
  - Unit tests: scale conversion (day/week/month), DST boundary, reverse dates, null date fallback.
  - UI tests: scale switch retention, filter interaction, bar tap -> detail navigation.
  - Perf check: macrobenchmark for scroll/render at 100/500/1000 bars.

## Testing & Quality
- DAO tests: guideline/themes/compass CRUD and indexes.
- Use‑case tests: scoring and clustering (deterministic fixtures).
- Migration tests: current v7 path.
- UI tests: two‑way buttons, diff modal flows, daily pin card.

## Legal & Wording
- Use general terms only: “今週の指針（週テーマ）”, “ロール最優先”. No branded terms/cards.

## Notes
 - App version: 0.1.0; internal DB schema v8 (independent lifecycles).
- All edits are logged in logs/ops.log. Apply incremental changes with tests per compile pass.

## P0 – Quadrant → ABC (New)
- DB: add tasks.urgency/importance/estimate_min (v8 migration) and indexes.
- Domain: PriorityClassifier with due-imminent promotion and role weight hooks.
- VM/Repo: upsertTaskClassified and observe weekly Q2 ratio.
- UI (Daily): Quick add with urgency/importance toggles, estimate, ABC preview; apply classified add.
- UI (Home): 2×2 quadrant grid (counts/top/estimate sum) leading to filtered lists.
- Actions: one-tap delegate (Q3) / archive (Q4) suggestions with Undo.
- Perf: quadrant list queries use new index; initial page size 50; <100ms switch.

## Testing – Quadrant/ABC
- Unit: classify boundaries, due-imminent promotion, role-weight, ranks, suggestions.
- DAO: Q2 weekly counts; performance on 10k rows.
- UI: ABC shown after add; suggestion chips apply state with Undo.

## TEA-15 – 改善インパクト × 実装コスト 実行計画

評価軸（3段階）
- 改善インパクト: High / Med / Low（ユーザー体験・継続利用への寄与）
- 実装コスト: High / Med / Low（設計・実装・検証の総工数）

### 10項目の優先度マトリクス（Impact × Cost）

| # | 課題 | 改善インパクト | 実装コスト | 優先度 | 理由（短く） |
|---|---|---|---|---|---|
| 1 | 初回入力の負担が高い | High | Med | P1 | 毎日の利用導線に直結し、離脱を下げる |
| 2 | 今日やるべき1〜3件の提示が弱い | High | Med | P1 | 実行開始までの迷いを最小化できる |
| 3 | 提案機能の透明性不足 | Med | Low | P2 | 信頼性向上に効くが基盤機能ほどではない |
| 4 | 差分適用UIの操作コスト | High | Med | P1 | 週次計画反映の完了率を上げる |
| 5 | フィルタ体験の弱さ | Med | Med | P2 | 中長期の運用効率を改善 |
| 6 | Gantt可読性不足 | Med | High | P3 | 価値は高いがUI改修範囲が広い |
| 7 | 日付データ整合性と説明不足 | High | Low | P1 | 不整合・混乱を低コストで予防可能 |
| 8 | 大量タスク時の性能課題 | High | High | P2 | 重要だが測定・最適化の工数が大きい |
| 9 | 振り返り指標の可視化不足 | Med | Med | P2 | 改善サイクルに必要、即効性は中程度 |
| 10 | アクセシビリティ/i18n不足 | Med | Med | P2 | 利用対象拡大に必須、段階導入が現実的 |

### 今週着手3件（Impact高 × Cost低〜中）

1. **#7 日付データ整合性と説明不足（P1）**
   - ゴール: 保存時に `startAt/endAt` の不正（null/逆転/範囲外）を検証し、ユーザーへ明示。
   - 成果物: バリデーション仕様、UI警告文言、単体テスト（正常/異常/境界）。
   - KPI: 日付関連保存エラー率、再編集発生率。

2. **#1 初回入力の負担が高い（P1）**
   - ゴール: Quick Addで最小入力（タイトル必須＋推奨初期値）を成立。
   - 成果物: 入力項目の段階開示、既定値ポリシー、入力時間計測ログ。
   - KPI: 新規タスク追加完了率、追加完了までの平均秒数。

3. **#2 今日やるべき1〜3件の提示が弱い（P1）**
   - ゴール: Daily画面に「Top Focus 1〜3」を常時表示。
   - 成果物: 選定ロジック（期限・優先・ロール重み）、表示コンポーネント、A/B評価観測。
   - KPI: 日次完了率、当日着手までの時間。

### 2週間の進め方（最小）
- Week 1: #7 仕様確定と実装・テスト、#1 UI最小改修。
- Week 2: #2 表示ロジック実装、#1/#7 の計測結果レビュー。
- リスク対策: 既存フローへの影響を抑えるため、機能フラグで段階有効化。
