package com.motarikegi.goalswipe.domain

import java.time.Duration
import java.time.Instant

typealias IntRank = Int

enum class ABC { A, B, C }

object AbcClassifierV2 {
    data class Rules(
        val dueSoonMinutes: Int = 24 * 60,
        val dueVsEstimateFactor: Double = 1.2,
        val roleUpThreshold: Double = 1.3,
        val roleDownThreshold: Double = 0.7,
    )

    data class Advice(
        val timeBlockSuggested: Boolean,
        val delegateSuggested: Boolean,
        val deleteSuggested: Boolean,
        val imminent: Boolean,
    )

    private fun effectiveImportance(importance: Int, roleWeight: Double, rules: Rules): Int {
        val i = importance.coerceIn(0, 2)
        return when {
            roleWeight >= rules.roleUpThreshold -> (i + 1).coerceAtMost(2)
            roleWeight <= rules.roleDownThreshold -> (i - 1).coerceAtLeast(0)
            else -> i
        }
    }

    private fun isImminent(dueAt: Instant?, estimateMin: Int?, rules: Rules): Boolean {
        return dueAt?.let { due ->
            val remainMin = Duration.between(Instant.now(), due).toMinutes()
            val threshold = maxOf(rules.dueSoonMinutes.toLong(), ((estimateMin ?: 0) * rules.dueVsEstimateFactor).toLong())
            remainMin <= threshold
        } ?: false
    }

    fun classify(
        urgency: Int,
        importance: Int,
        dueAt: Instant?,
        estimateMin: Int?,
        roleWeight: Double,
        rules: Rules = Rules(),
    ): Pair<ABC, IntRank> {
        val u = urgency.coerceIn(0, 2)
        val iEff = effectiveImportance(importance, roleWeight, rules)
        val imminent = isImminent(dueAt, estimateMin, rules)

        val isQ1 = (u >= 1 && iEff >= 1) || imminent
        val isQ2 = (u < 1 && iEff >= 1) && !imminent
        val letter = when {
            isQ1 -> ABC.A
            isQ2 -> ABC.B
            else -> ABC.C
        }

        val rank: Int = when (letter) {
            ABC.A -> when {
                imminent || (u == 2 && iEff == 2) -> 1
                (u == 2 || iEff == 2) -> 2
                else -> 3
            }
            ABC.B -> when {
                iEff == 2 -> 1
                (estimateMin ?: 0) >= 60 -> 2
                else -> 3
            }
            ABC.C -> when (u) {
                2 -> 1
                1 -> 2
                else -> 3
            }
        }
        return letter to rank
    }

    fun advise(
        urgency: Int,
        importance: Int,
        dueAt: Instant?,
        estimateMin: Int?,
        roleWeight: Double,
        rules: Rules = Rules(),
    ): Advice {
        val u = urgency.coerceIn(0, 2)
        val iEff = effectiveImportance(importance, roleWeight, rules)
        val imminent = isImminent(dueAt, estimateMin, rules)
        val isQ1 = (u >= 1 && iEff >= 1) || imminent
        val isQ2 = (u < 1 && iEff >= 1) && !imminent
        val isQ3 = (u >= 1 && iEff < 1) && !imminent
        val isQ4 = !isQ1 && !isQ2 && !isQ3
        return Advice(
            timeBlockSuggested = isQ2,
            delegateSuggested = isQ3,
            deleteSuggested = isQ4,
            imminent = imminent,
        )
    }
}

