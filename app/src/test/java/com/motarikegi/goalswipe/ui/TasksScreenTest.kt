package com.motarikegi.goalswipe.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class TasksScreenTest {

    @Test
    fun buildTaskSecondaryText_normal_allFields() {
        val actual = buildTaskSecondaryText(
            note = "設計書を更新",
            startDate = "2026-03-01",
            dueDate = "2026-03-05",
        )

        assertEquals("設計書を更新  ・  開始: 2026-03-01  ・  期限: 2026-03-05", actual)
    }

    @Test
    fun buildTaskSecondaryText_error_emptyAndNullValues() {
        val actual = buildTaskSecondaryText(
            note = "",
            startDate = null,
            dueDate = "",
        )

        assertEquals("", actual)
    }

    @Test
    fun buildTaskSecondaryText_boundary_onlyDueDate() {
        val actual = buildTaskSecondaryText(
            note = null,
            startDate = null,
            dueDate = "2026-03-31",
        )

        assertEquals("期限: 2026-03-31", actual)
    }

    @Test
    fun validateTaskDateInput_normal_validRangeAndOrder() {
        val actual = validateTaskDateInput(
            startDateText = "2026-03-01",
            dueDateText = "2026-03-31",
        )

        assertEquals(null, actual)
    }

    @Test
    fun validateTaskDateInput_error_invalidDueFormat() {
        val actual = validateTaskDateInput(
            startDateText = "2026-03-01",
            dueDateText = "2026/03/31",
        )

        assertEquals("終了日は YYYY-MM-DD 形式で入力してください", actual)
    }

    @Test
    fun validateTaskDateInput_boundary_startAfterDue() {
        val actual = validateTaskDateInput(
            startDateText = "2026-04-01",
            dueDateText = "2026-03-31",
        )

        assertEquals("開始日は終了日以前にしてください", actual)
    }
}
