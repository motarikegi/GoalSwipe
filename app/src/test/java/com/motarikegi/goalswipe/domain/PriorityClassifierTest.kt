package com.motarikegi.goalswipe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class PriorityClassifierTest {
    @Test
    fun basicQuadrants() {
        val now = Instant.now()
        val a = PriorityClassifier.classify(2, 2, null, null)
        assertEquals('A', a.abc)
        assertEquals(1, a.rank)

        val b = PriorityClassifier.classify(0, 2, null, null)
        assertEquals('B', b.abc)

        val cDelegate = PriorityClassifier.classify(2, 0, null, null)
        assertEquals('C', cDelegate.abc)
        assertTrue(cDelegate.delegateSuggested)

        val cDelete = PriorityClassifier.classify(0, 0, null, null)
        assertEquals('C', cDelete.abc)
        assertTrue(cDelete.deleteSuggested)
    }

    @Test
    fun boundaries() {
        val q1 = PriorityClassifier.classify(1, 1, null, null)
        assertEquals('A', q1.abc)

        val q2 = PriorityClassifier.classify(0, 1, null, null)
        assertEquals('B', q2.abc)

        val q3 = PriorityClassifier.classify(1, 0, null, null)
        assertEquals('C', q3.abc)
    }

    @Test
    fun dueImminentPromotion() {
        val dueSoon = Instant.now().plus(30, ChronoUnit.MINUTES)
        val res = PriorityClassifier.classify(0, 0, dueSoon, 20)
        assertEquals('A', res.abc)
        assertTrue(res.imminent)

        val dueFar = Instant.now().plus(2, ChronoUnit.DAYS)
        val res2 = PriorityClassifier.classify(0, 1, dueFar, 30)
        assertEquals('B', res2.abc)
    }

    @Test
    fun roleWeightAdjustment() {
        val up = PriorityClassifier.classify(0, 0, null, null, roleWeight = 1.4)
        assertEquals('B', up.abc)

        val down = PriorityClassifier.classify(1, 1, null, null, roleWeight = 0.6)
        assertEquals('C', down.abc)
    }

    @Test
    fun rankLogic() {
        val a2 = PriorityClassifier.classify(2, 1, null, null)
        assertEquals('A', a2.abc)
        assertEquals(2, a2.rank)

        val b1 = PriorityClassifier.classify(0, 2, null, 30)
        assertEquals('B', b1.abc)
        assertEquals(1, b1.rank)

        val b2 = PriorityClassifier.classify(0, 1, null, 90)
        assertEquals('B', b2.abc)
        assertEquals(2, b2.rank)

        val c3 = PriorityClassifier.classify(0, 0, null, null)
        assertEquals('C', c3.abc)
        assertEquals(3, c3.rank)
    }
}

