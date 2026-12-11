package io.github.karino2.tangocho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Sm2AlgorithmTest {

    @Test
    fun testInitialCardGoodRating() {
        val initial = CardProgress.DEFAULT // 0 0 2.5 0
        val now = 1000000L
        val result = Sm2Algorithm.calculate(initial, quality = 4, currentTimeMillis = now)

        assertEquals(1, result.reps)
        assertEquals(1, result.interval)
        assertTrue(result.easeFactor >= 1.3)
        assertEquals(now + 1 * 24 * 3600 * 1000L, result.dueDate)
    }

    @Test
    fun testSecondReviewGoodRating() {
        val progress = CardProgress(reps = 1, interval = 1, easeFactor = 2.5, dueDate = 0L)
        val now = 1000000L
        val result = Sm2Algorithm.calculate(progress, quality = 4, currentTimeMillis = now)

        assertEquals(2, result.reps)
        assertEquals(6, result.interval)
        assertEquals(now + 6 * 24 * 3600 * 1000L, result.dueDate)
    }

    @Test
    fun testAgainRatingResetsReps() {
        val progress = CardProgress(reps = 3, interval = 15, easeFactor = 2.5, dueDate = 0L)
        val now = 1000000L
        val result = Sm2Algorithm.calculate(progress, quality = 1, currentTimeMillis = now)

        assertEquals(0, result.reps)
        assertEquals(1, result.interval)
        assertTrue(result.easeFactor < 2.5) // EF drops on Again
        assertEquals(now + 1 * 24 * 3600 * 1000L, result.dueDate)
    }

    @Test
    fun testEasinessFactorMinimumBound() {
        var progress = CardProgress(reps = 1, interval = 1, easeFactor = 1.3, dueDate = 0L)
        repeat(5) {
            progress = Sm2Algorithm.calculate(progress, quality = 1)
        }
        assertTrue(progress.easeFactor >= 1.3)
        assertEquals(1.3, progress.easeFactor, 0.001)
    }
}
