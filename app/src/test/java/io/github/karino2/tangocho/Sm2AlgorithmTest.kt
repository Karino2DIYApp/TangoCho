package io.github.karino2.tangocho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Sm2AlgorithmTest {

    @Test
    fun testStep0GoodRating() {
        val initial = CardProgress.DEFAULT // 0 0L 2.5 0
        val now = 1000000L
        val result = Sm2Algorithm.calculate(initial, quality = 4, currentTimeMillis = now)

        assertEquals(1, result.reps)
        assertEquals(30 * 60 * 1000L, result.interval)
        assertTrue(result.easeFactor >= 1.3)
        assertEquals(now + 30 * 60 * 1000L, result.dueDate)
    }

    @Test
    fun testStep1GoodRating() {
        val progress = CardProgress(reps = 1, interval = 30 * 60 * 1000L, easeFactor = 2.5, dueDate = 0L)
        val now = 1000000L
        val result = Sm2Algorithm.calculate(progress, quality = 4, currentTimeMillis = now)

        assertEquals(2, result.reps)
        assertEquals(2 * 60 * 60 * 1000L, result.interval)
        assertEquals(now + 2 * 60 * 60 * 1000L, result.dueDate)
    }

    @Test
    fun testStep2GoodRating() {
        val progress = CardProgress(reps = 2, interval = 2 * 60 * 60 * 1000L, easeFactor = 2.5, dueDate = 0L)
        val now = 1000000L
        val result = Sm2Algorithm.calculate(progress, quality = 4, currentTimeMillis = now)

        assertEquals(3, result.reps)
        assertEquals(2 * 24 * 60 * 60 * 1000L, result.interval)
        assertEquals(now + 2 * 24 * 60 * 60 * 1000L, result.dueDate)
    }

    @Test
    fun testMaturePhaseExponentialGrowth() {
        val progress = CardProgress(reps = 3, interval = 2 * 24 * 3600 * 1000L, easeFactor = 2.5, dueDate = 0L)
        val now = 1000000L
        val result = Sm2Algorithm.calculate(progress, quality = 4, currentTimeMillis = now)

        assertEquals(4, result.reps)
        val expectedInterval = Math.round(2 * 24 * 3600 * 1000L * 2.5)
        assertEquals(expectedInterval, result.interval)
        assertEquals(now + expectedInterval, result.dueDate)
    }

    @Test
    fun testAgainRatingResetsRepsAndInterval() {
        val progress = CardProgress(reps = 3, interval = 15 * 24 * 3600 * 1000L, easeFactor = 2.5, dueDate = 0L)
        val now = 1000000L
        val result = Sm2Algorithm.calculate(progress, quality = 1, currentTimeMillis = now)

        assertEquals(0, result.reps)
        assertEquals(30 * 60 * 1000L, result.interval)
        assertTrue(result.easeFactor < 2.5) // EF drops on Again
        assertEquals(now + 30 * 60 * 1000L, result.dueDate)
    }

    @Test
    fun testEasinessFactorMinimumBound() {
        var progress = CardProgress(reps = 1, interval = 30 * 60 * 1000L, easeFactor = 1.3, dueDate = 0L)
        repeat(5) {
            progress = Sm2Algorithm.calculate(progress, quality = 1)
        }
        assertTrue(progress.easeFactor >= 1.3)
        assertEquals(1.3, progress.easeFactor, 0.001)
    }
}
