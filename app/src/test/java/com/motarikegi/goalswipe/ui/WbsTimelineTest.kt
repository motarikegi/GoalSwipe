package com.motarikegi.goalswipe.ui

import com.motarikegi.goalswipe.data.entity.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WbsTimelineTest {

    @Test
    fun computeTimelineSpan_月内期間をfractionへ変換する() {
        val monthStart = 1_000L
        val monthEnd = 2_000L

        val span = computeTimelineSpan(
            startMillis = 1_250L,
            endMillis = 1_750L,
            monthStartMillis = monthStart,
            monthEndMillis = monthEnd,
        )

        assertNotNull(span)
        assertEquals(0.25f, span!!.startFraction, 0.0001f)
        assertEquals(0.75f, span.endFraction, 0.0001f)
    }

    @Test
    fun computeTimelineSpan_startがendより後ならnull() {
        val span = computeTimelineSpan(
            startMillis = 2_000L,
            endMillis = 1_000L,
            monthStartMillis = 0L,
            monthEndMillis = 3_000L,
        )

        assertNull(span)
    }

    @Test
    fun computeTimelineSpan_月外入力は0から1にクランプされる() {
        val span = computeTimelineSpan(
            startMillis = 500L,
            endMillis = 2_500L,
            monthStartMillis = 1_000L,
            monthEndMillis = 2_000L,
        )

        assertNotNull(span)
        assertEquals(0f, span!!.startFraction, 0.0001f)
        assertEquals(1f, span.endFraction, 0.0001f)
    }

    @Test
    fun computeTimelineSpan_同一日のとき最小可視幅を確保する() {
        val span = computeTimelineSpan(
            startMillis = 1_500L,
            endMillis = 1_500L,
            monthStartMillis = 1_000L,
            monthEndMillis = 2_000L,
        )

        assertNotNull(span)
        assertEquals(0.5f, span!!.startFraction, 0.0001f)
        assertEquals(0.51f, span.endFraction, 0.0001f)
    }

    @Test
    fun computeTimelineSpan_月末一点でも可視幅を確保する() {
        val span = computeTimelineSpan(
            startMillis = 2_000L,
            endMillis = 2_000L,
            monthStartMillis = 1_000L,
            monthEndMillis = 2_000L,
        )

        assertNotNull(span)
        assertEquals(0.99f, span!!.startFraction, 0.0001f)
        assertEquals(1f, span.endFraction, 0.0001f)
    }

    @Test
    fun computeTimelineSpan_月範囲が不正ならnull() {
        val span = computeTimelineSpan(
            startMillis = 1_000L,
            endMillis = 1_500L,
            monthStartMillis = 2_000L,
            monthEndMillis = 1_000L,
        )

        assertNull(span)
    }

    @Test
    fun calculateMilestoneProgress_完了率を算出する() {
        val tasks = listOf(
            task(id = 1, isCompleted = true),
            task(id = 2, isCompleted = false),
            task(id = 3, isCompleted = true),
        )

        val progress = calculateMilestoneProgress(tasks)

        assertEquals(3, progress.totalCount)
        assertEquals(2, progress.completedCount)
        assertEquals(2f / 3f, progress.ratio, 0.0001f)
    }

    @Test
    fun calculateMilestoneWindow_タスクとマイルストーンから期間を算出する() {
        val tasks = listOf(
            task(id = 1, start = 1_100L, dueDate = 1_300L),
            task(id = 2, start = 1_050L, dueDate = 1_250L),
        )

        val window = calculateMilestoneWindow(tasks, milestoneDueDate = 1_400L)

        assertNotNull(window)
        assertEquals(1_050L, window!!.startMillis)
        assertEquals(1_400L, window.endMillis)
    }

    @Test
    fun calculateMilestoneWindow_候補日がなければnull() {
        val tasks = listOf(
            task(id = 1, start = null, dueDate = null),
            task(id = 2, start = null, dueDate = null),
        )

        val window = calculateMilestoneWindow(tasks, milestoneDueDate = null)

        assertNull(window)
    }

    private fun task(
        id: Long,
        isCompleted: Boolean = false,
        start: Long? = null,
        dueDate: Long? = null,
    ): TaskEntity {
        return TaskEntity(
            id = id,
            goalId = 1L,
            title = "task-$id",
            isCompleted = isCompleted,
            start = start,
            dueDate = dueDate,
        )
    }
}
