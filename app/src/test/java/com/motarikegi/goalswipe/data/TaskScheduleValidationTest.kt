package com.motarikegi.goalswipe.data

import org.junit.Assert.assertTrue
import org.junit.Test

class TaskScheduleValidationTest {

    @Test
    fun `正常系 - 開始日と終了日が同日または昇順なら例外なし`() {
        validateTaskSchedule(startAt = 1_700_000_000_000, endAt = 1_700_000_000_000, dueDate = null)
        validateTaskSchedule(startAt = 1_700_000_000_000, endAt = 1_700_086_400_000, dueDate = null)
    }

    @Test
    fun `異常系 - 開始日が終了日より後なら例外`() {
        val error = runCatching {
            validateTaskSchedule(startAt = 1_700_086_400_000, endAt = 1_700_000_000_000, dueDate = null)
        }.exceptionOrNull()

        assertTrue("startAt>endAt should throw IllegalArgumentException", error is IllegalArgumentException)
    }

    @Test
    fun `境界値 - サポート上限超過の日付なら例外`() {
        val error = runCatching {
            validateTaskSchedule(startAt = 0L, endAt = 4_102_444_800_001L, dueDate = null)
        }.exceptionOrNull()

        assertTrue("date out of supported range should throw IllegalArgumentException", error is IllegalArgumentException)
    }
}
