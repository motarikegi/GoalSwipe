package com.motarikegi.goalswipe.domain

import java.time.Duration
import java.time.Instant

/**
 * Eisenhower quadrant -> ABC conversion with boundary adjustments.
 * urgency, importance: 0..2 (low/med/high)
 * Returns Pair(letter, rank) where rank is 1..3 (1 is highest within the letter group)
 */
object PriorityClassifier {
    data class Result(
        val abc: Char, // 'A' | 'B' | 'C'
        val rank: Int, // 1..3
        val delegateSuggested: Boolean,
        val deleteSuggested: Boolean,
        val timeBlockSuggested: Boolean,
        val imminent: Boolean,
    )

    data class Rules(
        val dueSoonMinutes: Int = 24 * 60,
        val dueVsEstimateFactor: Double = 1.2,
        val roleUpThreshold: Double = 1.3,
        val roleDownThreshold: Double = 0.7,
    )

    fun classify(
        urgency: Int,
        importance: Int,
        dueAt: Instant?,
        estimateMin: Int?,
        roleWeight: Double = 1.0,
        rules: Rules = Rules(),
    ): Result {
        val u = urgency.coerceIn(0, 2)
        val iRaw = importance.coerceIn(0, 2)
        val iEff = when {
            roleWeight >= rules.roleUpThreshold -> (iRaw + 1).coerceAtMost(2)
            roleWeight <= rules.roleDownThreshold -> (iRaw - 1).coerceAtLeast(0)
            else -> iRaw
        }

        val imminent = dueAt?.let { due ->
            val remainingMin = Duration.between(Instant.now(), due).toMinutes()
            val threshold = maxOf(rules.dueSoonMinutes.toLong(), ((estimateMin ?: 0) * rules.dueVsEstimateFactor).toLong())
            remainingMin <= threshold
        } ?: false

        val isQ1 = (u >= 1 && iEff >= 1) || imminent
        val isQ2 = (u < 1 && iEff >= 1) && !imminent
        val isQ3 = (u >= 1 && iEff < 1) && !imminent

        val letter = when {
            isQ1 -> 'A'
            isQ2 -> 'B'
            else -> 'C'
        }

        val rank = when (letter) {
            'A' -> when {
                imminent || (u == 2 && iEff == 2) -> 1
                (u == 2 || iEff == 2) -> 2
                else -> 3
            }
            'B' -> when {
                iEff == 2 -> 1
                (estimateMin ?: 0) >= 60 -> 2
                else -> 3
            }
            'C' -> when (u) {
                2 -> 1
                1 -> 2
                else -> 3
            }
            else -> 3
        }

        val delegateSuggested = isQ3
        val deleteSuggested = !isQ1 && !isQ2 && !isQ3 // Q4
        val timeBlockSuggested = isQ2

        return Result(
            abc = letter,
            rank = rank,
            delegateSuggested = delegateSuggested,
            deleteSuggested = deleteSuggested,
            timeBlockSuggested = timeBlockSuggested,
            imminent = imminent,
        )
    }
}

