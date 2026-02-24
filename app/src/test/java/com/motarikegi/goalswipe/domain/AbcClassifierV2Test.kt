package com.motarikegi.goalswipe.domain

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.time.Instant

@Suppress("unused")
class AbcClassifierV2Test : StringSpec({

    "Q1: imminent boundary promotes to A1 (due <= max(24h, est*1.2))" {
        val now = Instant.now()
        val estimate = 120 // min
        val thresholdMin = maxOf(24*60, (estimate * 1.2).toInt())
        val due = now.plusSeconds((thresholdMin * 60L) - 30) // just within threshold
        val (abc, rank) = AbcClassifierV2.classify(urgency = 0, importance = 0, dueAt = due, estimateMin = estimate, roleWeight = 1.0)
        abc shouldBe ABC.A
        rank shouldBe 1
        val adv = AbcClassifierV2.advise(0,0,due,estimate,1.0)
        adv.imminent shouldBe true
    }

    "Q1: not imminent just over boundary stays non-imminent" {
        val now = Instant.now()
        val estimate = 60
        val thresholdMin = maxOf(24*60, (estimate * 1.2).toInt())
        val due = now.plusSeconds((thresholdMin * 60L) + 90) // just over
        val adv = AbcClassifierV2.advise(0,0,due,estimate,1.0)
        adv.imminent shouldBe false
    }

    "Q2: time block suggested when important but not urgent" {
        val adv = AbcClassifierV2.advise(urgency = 0, importance = 2, dueAt = null, estimateMin = 45, roleWeight = 1.0)
        adv.timeBlockSuggested shouldBe true
        val (abc, _) = AbcClassifierV2.classify(0,2,null,45,1.0)
        abc shouldBe ABC.B
    }

    "Q3: urgent but not important stays C" {
        val adv = AbcClassifierV2.advise(urgency = 2, importance = 0, dueAt = null, estimateMin = 15, roleWeight = 1.0)
        adv.timeBlockSuggested shouldBe false
        adv.deleteSuggested shouldBe false
        val (abc, _) = AbcClassifierV2.classify(2,0,null,15,1.0)
        abc shouldBe ABC.C
    }

    "Q4: delete suggested when neither urgent nor important" {
        val adv = AbcClassifierV2.advise(urgency = 0, importance = 0, dueAt = null, estimateMin = null, roleWeight = 1.0)
        adv.deleteSuggested shouldBe true
        val (abc, _) = AbcClassifierV2.classify(0,0,null,null,1.0)
        abc shouldBe ABC.C
    }

    "Role weight upshifts importance (learning correction)" {
        val (abc, _) = AbcClassifierV2.classify(urgency = 0, importance = 1, dueAt = null, estimateMin = 30, roleWeight = 1.3)
        abc shouldBe ABC.B
    }

    "Role weight downshifts importance (learning correction)" {
        val (abc, _) = AbcClassifierV2.classify(urgency = 0, importance = 1, dueAt = null, estimateMin = 30, roleWeight = 0.6)
        abc shouldBe ABC.C
    }

    "Inputs are clamped to valid range" {
        val (abc1, _) = AbcClassifierV2.classify(urgency = 5, importance = 5, dueAt = null, estimateMin = null, roleWeight = 1.0)
        abc1 shouldBe ABC.A
        val (abc2, _) = AbcClassifierV2.classify(urgency = -2, importance = -3, dueAt = null, estimateMin = null, roleWeight = 1.0)
        abc2 shouldBe ABC.C
    }
})
