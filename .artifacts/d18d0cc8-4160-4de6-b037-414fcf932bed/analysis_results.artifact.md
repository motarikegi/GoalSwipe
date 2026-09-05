# MonthlyScreen.kt Code Analysis & Suggestions

This document analyzes the current implementation of `MonthlyScreen.kt` and proposes improvements to enhance maintainability, performance, and idiomatic use of Jetpack Compose.

## 1. Logic Distribution (UI vs. ViewModel)

### Current Issue
`MonthlyScreen` contains significant business logic for filtering, grouping, and associating tasks with milestones. This logic is executed during recomposition (wrapped in `remember` blocks).

```kotlin
val linkedTasksByMilestoneId = remember(sourceTasks, visibleMilestones, dueThisMonthOnly, monthStart, monthEnd) {
    visibleMilestones.associate { milestone ->
        // Complex filtering and sorting logic...
    }
}
```

### Suggestion
Move this logic to `TaskViewModel`. The ViewModel should provide a combined `StateFlow` or `State` that the UI can directly consume.

**Benefits:**
- **Testability**: The association logic can be unit tested without UI.
- **Performance**: Heavy calculations happen off the main thread (if using `flowOn(Dispatchers.Default)`).
- **Separation of Concerns**: The UI remains declarative and focused on rendering.

---

## 2. State Management & Initialization

### Current Issue
The screen uses `LaunchedEffect` and `produceState` to handle initialization and milestone observation.

```kotlin
LaunchedEffect(monthStart) {
    runCatching { viewModel.ensureMonthlyPlan(monthStart) }.onSuccess { ... }
}

val milestones: State<List<MonthlyMilestoneEntity>> = produceState(...) {
    viewModel.observeMilestones(planId!!).collect { value = it }
}
```

### Suggestion
The ViewModel should manage the lifecycle of the "active monthly plan".
1. The UI passes `monthStart` to a ViewModel method like `loadMonthlyPlan(monthStart)`.
2. The ViewModel updates an internal `MutableStateFlow` with the plan data.
3. The UI observes a single `uiState` flow.

---

## 3. Date and Time Handling

### Current Issue
Uses `java.util.Calendar` and `DAY_MILLIS` constants. `Calendar` is notoriously difficult to work with and verbose.

### Suggestion
Switch to `java.time` (API 26+) or use Kotlinx-datetime.
- Use `LocalDate` for month and day calculations.
- Use `Instant` for timestamps.
- Modern APIs handle leap years, month lengths, and time zones much more reliably.

---

## 4. UI Componentization

### Current Issue
`MonthlyScreen` is a large Composable function (~200 lines). The `LazyColumn` content is mixed with filter logic and item rendering.

### Suggestion
Extract sub-components:
- `MonthlyHeader`: Top bar and summary.
- `MilestoneFilterGroup`: The `FilterChip` row.
- `MilestoneSection`: Renders a milestone header and its linked tasks.
- `GanttChartSection`: The Gantt chart logic.

---

## 5. Performance & Lazy Loading

### Current Issue
`MonthlyGanttChart` renders a `Row` with `repeat(dayCount)`. While 30 items are fine, the `horizontalScroll` is applied to a `Column` containing many `Row`s.

### Suggestion
- Consider if the Gantt chart should be part of the `LazyColumn` or a sticky header.
- Use `Modifier.drawBehind` or a custom `Layout` if the chart becomes more complex, rather than deeply nested `Box` and `Row` hierarchies.

---

## 6. Small Improvements & Best Practices

- **Hardcoded Strings**: Move "月間プラン", "管理", "未完了のみ" to `strings.xml`.
- **HorizontalDivider**: Instead of placing it after every task in `LazyColumn`, consider using item spacing or a custom decorator to avoid a trailing divider at the end of a list.
- **Error Handling**: The current `loadError` logic is scattered. Consolidate into a `UiState.Error` object.
- **ListItem**: The `ListItem` usage is good, but `supportingContent` could be more structured.

---

## Summary of Proposed Refactoring

1. **Define a UI State**:
   ```kotlin
   data class MonthlyUiState(
       val milestones: List<MilestoneWithTasks> = emptyList(),
       val ganttBars: List<GanttBar> = emptyList(),
       val isLoading: Boolean = false,
       val error: String? = null
   )
   ```

2. **Update ViewModel**:
   Implement a `StateFlow<MonthlyUiState>` that reacts to filter changes and plan loading.

3. **Simplify Composable**:
   ```kotlin
   @Composable
   fun MonthlyScreen(viewModel: TaskViewModel) {
       val uiState by viewModel.monthlyUiState.collectAsState()
       // ... simple rendering logic ...
   }
   ```
