package com.motarikegi.goalswipe.domain

import com.motarikegi.goalswipe.data.entity.CompassItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompassThemeSummarizerTest {

    private val summarizer = CompassThemeSummarizer()

    @Test
    fun summarize_returnsTopThemes_whenCompassHasData() {
        val weekStart = 1700000000000L
        val items = listOf(
            compass(weekStart, 1, "営業資料を改善して提案精度を上げる", "営業"),
            compass(weekStart, 2, "営業トークを録音して改善", "営業"),
            compass(weekStart, 3, "学習計画を見直して継続する", "学習"),
        )

        val actual = summarizer.summarize(items)

        assertEquals("最大3件まで返す", 3, actual.size)
        assertTrue("営業が上位候補に含まれる", actual.any { it.tagsCsv == "営業" })
    }

    @Test
    fun summarize_returnsEmpty_whenCompassIsEmpty() {
        val actual = summarizer.summarize(emptyList())

        assertTrue("データなしは空結果", actual.isEmpty())
    }

    @Test
    fun summarize_excludesShortAndStopWords_onBoundary() {
        val weekStart = 1700000000000L
        val items = listOf(
            compass(weekStart, 1, "の を に は", "週"),
            compass(weekStart, 2, "a i", "x"),
            compass(weekStart, 3, "設計改善", "設計"),
        )

        val actual = summarizer.summarize(items)

        assertTrue("有効語が1件以上抽出される", actual.isNotEmpty())
        assertTrue("設計タグが候補に含まれる", actual.any { it.tagsCsv == "設計" })
    }

    @Test(expected = IllegalArgumentException::class)
    fun constructor_throws_whenMaxThemesIsInvalid() {
        CompassThemeSummarizer(maxThemes = 0)
    }

    private fun compass(weekStart: Long, roleId: Long, goal: String, tag: String?): CompassItemEntity {
        return CompassItemEntity(
            weekStart = weekStart,
            roleId = roleId,
            goal = goal,
            themeTag = tag,
            priority = 1,
        )
    }
}
