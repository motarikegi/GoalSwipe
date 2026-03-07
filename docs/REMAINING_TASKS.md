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
