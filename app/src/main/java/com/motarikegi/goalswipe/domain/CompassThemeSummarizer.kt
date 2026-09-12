package com.motarikegi.goalswipe.domain

import com.motarikegi.goalswipe.data.entity.CompassItemEntity
import java.util.Locale
import kotlin.math.ln

/**
 * Compass項目から週テーマ候補を抽出する簡易TF-IDFクラスタ。
 */
class CompassThemeSummarizer(
    private val maxThemes: Int = DEFAULT_MAX_THEMES,
) {
    init {
        require(maxThemes >= 1) { "maxThemes must be >= 1" }
    }

    data class ThemeCandidate(
        val title: String,
        val tagsCsv: String,
        val score: Double,
    )

    fun summarize(items: List<CompassItemEntity>): List<ThemeCandidate> {
        if (items.isEmpty()) return emptyList()

        val docs = items.map { toDocTerms(it) }.filter { it.isNotEmpty() }
        if (docs.isEmpty()) return emptyList()

        val docFreq = mutableMapOf<String, Int>()
        docs.forEach { terms ->
            terms.toSet().forEach { term ->
                docFreq[term] = docFreq.getOrDefault(term, 0) + 1
            }
        }

        val docCount = docs.size.toDouble()
        val themeScores = mutableMapOf<String, Double>()
        docs.forEach { terms ->
            val termFreq = terms.groupingBy { it }.eachCount()
            val totalTerms = terms.size.toDouble().coerceAtLeast(1.0)
            termFreq.forEach { (term, count) ->
                val tf = count / totalTerms
                val df = docFreq.getOrDefault(term, 1).toDouble()
                val idf = ln(1.0 + (docCount / df))
                val score = tf * idf
                themeScores[term] = themeScores.getOrDefault(term, 0.0) + score
            }
        }

        return themeScores.entries
            .sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key })
            .take(maxThemes)
            .mapIndexed { index, entry ->
                ThemeCandidate(
                    title = "${index + 1}. ${entry.key}",
                    tagsCsv = entry.key,
                    score = entry.value,
                )
            }
    }

    private fun toDocTerms(item: CompassItemEntity): List<String> {
        val raw = buildList {
            add(item.goal)
            item.themeTag?.let {
                add(it)
                add(it) // tagを少し強調して候補に反映しやすくする
            }
        }
        return raw
            .flatMap { tokenize(it) }
            .map { it.lowercase(Locale.ROOT) }
            .filter { it.length >= MIN_TERM_LENGTH }
            .filterNot { STOP_WORDS.contains(it) }
    }

    private fun tokenize(text: String): List<String> {
        return text.split(TOKEN_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    companion object {
        private const val DEFAULT_MAX_THEMES = 3
        private const val MIN_TERM_LENGTH = 2
        private val TOKEN_SPLIT_REGEX = Regex("[\\s,./|・、:：;；()\\[\\]{}!！?？\\-＿]+")
        private val STOP_WORDS = setOf(
            "の", "を", "に", "が", "は", "と", "する", "した", "して", "ため", "こと", "今週", "週", "goal", "open"
        )
    }
}
