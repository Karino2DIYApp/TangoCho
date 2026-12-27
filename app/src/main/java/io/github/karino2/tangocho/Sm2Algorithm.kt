package io.github.karino2.tangocho

object Sm2Algorithm {
    fun calculate(
        progress: CardProgress,
        quality: Int,
        currentTimeMillis: Long = System.currentTimeMillis()
    ): CardProgress {
        val q = quality.coerceIn(0, 5)
        val efDelta = 0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)
        val newEf = maxOf(1.3, progress.easeFactor + efDelta)

        val (newReps, newInterval) = if (q < 3) {
            0 to (30L * 60L * 1000L)
        } else {
            val reps = progress.reps
            when (reps) {
                0 -> 1 to (30L * 60L * 1000L)
                1 -> 2 to (2L * 60L * 60L * 1000L)
                2 -> 3 to (2L * 24L * 60L * 60L * 1000L)
                else -> {
                    val nextInterval = maxOf(24L * 60L * 60L * 1000L, Math.round(progress.interval * newEf))
                    (reps + 1) to nextInterval
                }
            }
        }

        val dueDate = if (q < 3) {
            currentTimeMillis
        } else {
            currentTimeMillis + newInterval
        }
        return CardProgress(newReps, newInterval, newEf, dueDate)
    }
}
